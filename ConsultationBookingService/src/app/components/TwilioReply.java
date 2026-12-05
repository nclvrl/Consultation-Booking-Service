package app.components;

import com.google.gson.annotations.SerializedName;

public class TwilioReply {

	private String body;
	private String to;
	private String status;

	@SerializedName("messaging_service_sid")
	private String messageServiceId;

	public String getMessageServiceId() { return messageServiceId; }
	public void setMessageServiceId(String messageServiceId) { this.messageServiceId = messageServiceId; }
	public String getBody() { return body; }
	public void setBody(String body) { this.body = body; }
	public String getTo() { return to; }
	public void setTo(String to) { this.to = to; }
	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }

	@Override
	public String toString() {
		return "TwilioReply [body=" + body + ", to=" + to + ", status=" + status
				+ ", messageServiceId=" + messageServiceId + "]";
	}
}
