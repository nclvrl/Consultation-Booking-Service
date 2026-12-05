package app.components;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import app.entities.Appointment;
import app.entities.AppointmentStatus;
import app.entities.ConsultationSlot;
import app.entities.Course;
import app.entities.Professor;
import app.entities.Section;
import app.entities.SlotStatus;
import app.entities.Student;
import app.repositories.AppointmentRepository;
import app.repositories.CourseRepository;
import app.repositories.SectionRepository;
import app.repositories.SlotRepository;
import app.rest.dto.SlotRequest;
import app.rest.dto.AppointmentRequest;

import app.rest.errorhandlers.BadRequestException;
import app.rest.errorhandlers.ConflictException;
import app.rest.errorhandlers.NotFoundException;

@Component
@Transactional
public class ConsultationService {
	
	@Autowired private SlotRepository slotRepo;
	@Autowired private SectionRepository sectionRepo;
	@Autowired private CourseRepository courseRepo;
	@Autowired private AppointmentRepository appointmentRepo;
	@Autowired private DirectoryService ds;
	@Autowired private NotificationService notifications;

	public ConsultationSlot createSlot(SlotRequest s) {
//		if(!slotRepo.existsBySectionId(s.getSectionId())) {
//			throw new NotFoundException("Section " + s.getSectionId() + "not found");
//		}
		if(s.getMinStudents() > s.getMaxStudents()) {
			throw new BadRequestException("Minimum number of students (" + s.getMinStudents()
			+ ") exceeds maximum capacity of students (" + s.getMaxStudents() + ") for the slot");
		}
		
		LocalDateTime slotEndTime = s.getStartTime().plusMinutes( (long) s.getDurationMinutes());
		
		List<ConsultationSlot> overlappingSlots = slotRepo.checkOverlap(
				s.getFacultyId(), SlotStatus.CANCELLED, s.getStartTime(), slotEndTime);
		
		if(!overlappingSlots.isEmpty()) {
			throw new ConflictException("Professor already has a slot booked around that time.");
		}
			
		ConsultationSlot slot = new ConsultationSlot();
		Section section = findSection(s.getSectionId());
		slot.setSection(section);
		slot.setStartTime(s.getStartTime());
		slot.setDurationMinutes(s.getDurationMinutes());
		slot.setLocation(s.getLocation());
		slot.setMinStudents(s.getMinStudents());
		slot.setMaxStudents(s.getMaxStudents());
		slot.setStatus(SlotStatus.OPEN);
		slot.setReminderSent(false);
		
		return slotRepo.save(slot);
		
	}
	
	public Appointment bookAppointment(AppointmentRequest a) {
		ConsultationSlot slot = getSlot(a.getSlotId());
		Student student = ds.getStudent(a.getStudentId());
		if(slot.getStatus() == SlotStatus.CANCELLED || slot.getStatus() == SlotStatus.COMPLETED || !slot.getStartTime().isAfter(LocalDateTime.now())) {
			throw new ConflictException("Chosen slot is unavailable.");
		}
		if(appointmentRepo.existsBySlotIdAndStudentStudentIdAndStatus(a.getSlotId(), a.getStudentId(), AppointmentStatus.BOOKED)) {
			throw new ConflictException("Chosen slot " + a.getSlotId() + "is already booked by student " 
			+ a.getStudentId() + ".");
		}
		int bookedCount = ds.getBookedCount(a.getSlotId());
		if(bookedCount >= slot.getMaxStudents()) {
			throw new ConflictException("Chosen slot " + a.getSlotId() + "is fully booked.");
		}
		Appointment appointment = new Appointment();
		appointment.setBookedAt(LocalDateTime.now());
		appointment.setSlot(slot);
		appointment.setStudent(student);
		appointment.setStatus(AppointmentStatus.BOOKED);
		appointment.setTopic(a.getTopic());
		Appointment res = appointmentRepo.save(appointment);
		
		bookedCount = ds.getBookedCount(a.getSlotId());
		
		if(slot.getStatus() == SlotStatus.CONFIRMED) {
			// slot pushing through, student is notified
			notifications.sendSms(student.getPhoneNumber(),
					"Booked: the " + notifications.describe(slot) + " is confirmed and pushing through.");
		}
		else if(bookedCount == slot.getMinStudents() && slot.getStatus() == SlotStatus.OPEN) {
			slot.setStatus(SlotStatus.CONFIRMED);
			slotRepo.save(slot);
			notifications.notifyStudentsAndProfessor(slot,
					appointmentRepo.findBySlotIdAndStatus(slot.getId(), AppointmentStatus.BOOKED),
					"Confirmed: the " + notifications.describe(slot) + " reached " + bookedCount
					+ " students and is pushing through.");
		}

		return res;
		
	}
	
	public void cancelAppointment(Long appointmentId) {
		cancelInternal(getAppointment(appointmentId));
	}
	
	public void deleteSlot(Long slotId) {
		ConsultationSlot slot = getSlot(slotId);
		List<Appointment> bookedAppointments = appointmentRepo.findBySlotIdAndStatus(slotId, AppointmentStatus.BOOKED);
		for(Appointment appointment : bookedAppointments) {
			appointment.setStatus(AppointmentStatus.CANCELLED);
			appointmentRepo.save(appointment);
		}
		slot.setStatus(SlotStatus.CANCELLED);
		slotRepo.save(slot);

		// SMS the concerning student and professor
		notifications.notifyStudentsAndProfessor(slot, bookedAppointments,
				"Cancelled: the " + notifications.describe(slot) + " was removed by the professor.");
	}
	
	public ConsultationSlot getSlot(Long slotId) {
		return slotRepo.findById(slotId)
				.orElseThrow(() -> new NotFoundException("Slot " + slotId + " not found"));
	}
	
	public List<ConsultationSlot> findSlots() {
		return slotRepo.findAll();
	}
	
	public Appointment getAppointment(Long appointmentId) {
		return appointmentRepo.findById(appointmentId)
				.orElseThrow(() -> new NotFoundException("Appointment " + appointmentId + " not found"));
	}
	
	public List<Appointment> findAppointment(Long slotId) {
		return appointmentRepo.findBySlotId(slotId);
	}

	public Section findSection(Long sectionId) {
		return sectionRepo.findById(sectionId)
				.orElseThrow(() -> new NotFoundException("Section " + sectionId + " not found"));
	}
	private void cancelInternal(Appointment a) {
		if (a.getStatus() == AppointmentStatus.CANCELLED)
			return;

		a.setStatus(AppointmentStatus.CANCELLED);
		appointmentRepo.save(a);

		ConsultationSlot slot = a.getSlot();
		int booked = ds.getBookedCount(slot.getId());

		if (slot.getStatus() == SlotStatus.CONFIRMED
				&& booked < slot.getMinStudents()
				&& slot.getStartTime().isAfter(LocalDateTime.now().plusHours(24))) {

			slot.setStatus(SlotStatus.OPEN);
			slotRepo.save(slot);
			notifications.notifySlotReopened(slot,
					appointmentRepo.findBySlotIdAndStatus(slot.getId(), AppointmentStatus.BOOKED));
		}
	}
	
	
	
}