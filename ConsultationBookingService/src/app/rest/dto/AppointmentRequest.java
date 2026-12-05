package app.rest.dto;

import java.time.LocalDateTime;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import javax.validation.constraints.Pattern;

public class AppointmentRequest {

	@NotBlank @Pattern(regexp = "\\d{6}", message = "must be 6 digits")
	private String studentId;
	
	@NotNull
	private Long slotId;
	
	
	@NotBlank @Size(max = 255)
	private String topic;

	public String getStudentId() { return studentId; }
	public void setStudentId(String studentId) { this.studentId = studentId; }
	public Long getSlotId() { return slotId; }
	public void setSlotId(Long slotId) { this.slotId = slotId; }
	public String getTopic() { return topic; }
	public void setTopic(String topic) { this.topic = topic; }
	
	
}