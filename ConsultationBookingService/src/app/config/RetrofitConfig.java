package app.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import app.retrofit.TwilioApi;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

@Configuration
public class RetrofitConfig {

	@Bean
	public TwilioApi twilioApi() {
		return new Retrofit.Builder()
				.baseUrl("http://localhost:9997/")
				.addConverterFactory(GsonConverterFactory.create())
				.build().create(TwilioApi.class);
	}
}
