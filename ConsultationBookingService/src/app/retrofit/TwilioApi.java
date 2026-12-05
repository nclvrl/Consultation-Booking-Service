package app.retrofit;

import app.components.TwilioReply;
import retrofit2.Call;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.Header;
import retrofit2.http.POST;

public interface TwilioApi {

	@FormUrlEncoded
	@POST("fake_twilio/send")
	Call<TwilioReply> send(@Field("To") String to,
	                       @Field("MessagingServiceSid") String msgServiceSid,
	                       @Field("Body") String body,
	                       @Header("Authorization") String auth);
}
