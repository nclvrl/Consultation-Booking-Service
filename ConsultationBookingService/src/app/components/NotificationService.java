package app.components;

import java.time.format.DateTimeFormatter;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import app.entities.Appointment;
import app.entities.ConsultationSlot;
import app.entities.Professor;
import app.entities.Section;
import app.retrofit.TwilioApi;
import okhttp3.Credentials;
import retrofit2.Response;

@Component
public class NotificationService {

	private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("MMM d, h:mm a");

	private static final String MSG_SERVICE_ID = "MG9ed621bcaf657c21bdf9de98647efc3c";
	private static final String ACCT_ID = "AC7d52d386c10c7c41a3e653d53fcd1b50";
	private static final String CREDS = "910931f86fa37a5766293aed1d198fcd";
	private static final String AUTH = Credentials.basic(ACCT_ID, CREDS);

	@Autowired
	private TwilioApi api;

	// Logs the reply; on failure logs the error and continues, so the booking is not rolled back.
	public void sendSms(String toNumber, String message) {
		try {
			Response<TwilioReply> resp = api.send(toNumber, MSG_SERVICE_ID, message, AUTH).execute();
			if (resp.isSuccessful()) {
				logger.info("SMS sent: {}", resp.body());
			} else {
				logger.error("SMS to {} failed: HTTP {}", toNumber, resp.code());
			}
		} catch (Exception e) {
			logger.error("SMS to {} failed: {}", toNumber, e.getMessage());
		}
	}

	// sends a message to every student in the list and to the professor in the slot.
	public void notifyStudentsAndProfessor(ConsultationSlot slot, List<Appointment> appointments, String message) {
		for (Appointment a : appointments) {
			sendSms(a.getStudent().getPhoneNumber(), message);
		}
		Professor professor = slot.getSection().getProfessor();
		sendSms(professor.getPhoneNumber(), message);
	}

	// Cancellation causes a Confiremd slot to below its minimum (more than 24 hours before start).
	public void notifySlotReopened(ConsultationSlot slot, List<Appointment> remaining) {
		notifyStudentsAndProfessor(slot, remaining,
				"Update: a student cancelled, so the " + describe(slot)	+ " is no longer confirmed. It still goes ahead if another student books before the 24-hour cutoff.");
	}


	public String describe(ConsultationSlot slot) {
		Section section = slot.getSection();
		return section.getCourse().getCode() + "-" + section.getSectionCode()+ " consultation on " + slot.getStartTime().format(TIME_FORMAT)+ " at " + slot.getLocation();
	}
}
