package app.components;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import app.entities.Appointment;
import app.entities.AppointmentStatus;
import app.entities.ConsultationSlot;
import app.entities.SlotStatus;
import app.repositories.AppointmentRepository;
import app.repositories.SlotRepository;

@Component
@Transactional
public class SlotScheduler {

	private static final Logger logger = LoggerFactory.getLogger(SlotScheduler.class);

	@Autowired private SlotRepository slotRepo;
	@Autowired private AppointmentRepository appointmentRepo;
	@Autowired private NotificationService notifications;

	// open slots that reached the 24-hour cutoff, confirm them if they have enough students, otherwise cancel slot and appointments
	
	@Scheduled(fixedRateString = "${scheduler.rate-ms:300000}", initialDelay = 10000)
	public void finalizeSlots() {
		LocalDateTime cutoff = LocalDateTime.now().plusHours(24);

		for (ConsultationSlot slot : slotRepo.findByStatusAndStartTimeBefore(SlotStatus.OPEN, cutoff)) {
			List<Appointment> booked = appointmentRepo.findBySlotIdAndStatus(slot.getId(), AppointmentStatus.BOOKED);

			if (booked.size() >= slot.getMinStudents()) {
				slot.setStatus(SlotStatus.CONFIRMED);
				slotRepo.save(slot);
				logger.info("Slot {} confirmed at cutoff ({} students)", slot.getId(), booked.size());
				notifications.notifyStudentsAndProfessor(slot, booked,
						"Confirmed: the " + notifications.describe(slot) + " is pushing through.");
			} else {
				slot.setStatus(SlotStatus.CANCELLED);
				slotRepo.save(slot);
				for (Appointment a : booked) {
					a.setStatus(AppointmentStatus.CANCELLED);
					appointmentRepo.save(a);
				}
				logger.info("Slot {} cancelled at cutoff ({} of {} students)", slot.getId(), booked.size(),
						slot.getMinStudents());
				notifications.notifyStudentsAndProfessor(slot, booked,
						"Cancelled: the " + notifications.describe(slot)
								+ " was cancelled for lack of participants.");
			}
		}
	}

	// confirmed slots starting in the next hour that haven't been reminded yet
	@Scheduled(fixedRateString = "${scheduler.rate-ms:300000}", initialDelay = 20000)
	public void sendReminders() {
		LocalDateTime now = LocalDateTime.now();

		for (ConsultationSlot slot : slotRepo.findByReminderSentFalseAndStatusAndStartTimeBetween(
				SlotStatus.CONFIRMED, now, now.plusMinutes(60))) {
			List<Appointment> booked = appointmentRepo.findBySlotIdAndStatus(slot.getId(), AppointmentStatus.BOOKED);
			notifications.notifyStudentsAndProfessor(slot, booked,
					"Reminder: your " + notifications.describe(slot) + " starts within the hour.");
			slot.setReminderSent(true);
			slotRepo.save(slot);
			logger.info("Reminder sent for slot {}", slot.getId());
		}
	}

	// confirmed slots whose end time has passed turn into completed
	@Scheduled(fixedRateString = "${scheduler.rate-ms:300000}", initialDelay = 30000)
	public void completePastSlots() {
		LocalDateTime now = LocalDateTime.now();

		for (ConsultationSlot slot : slotRepo.findByStatusAndStartTimeBefore(SlotStatus.CONFIRMED, now)) {
			LocalDateTime end = slot.getStartTime().plusMinutes(slot.getDurationMinutes());
			if (end.isBefore(now)) {
				slot.setStatus(SlotStatus.COMPLETED);
				slotRepo.save(slot);
				logger.info("Slot {} completed", slot.getId());
			}
		}
	}
}
