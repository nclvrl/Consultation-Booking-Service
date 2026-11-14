package app.rest.controllers;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.validation.Valid;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import app.components.ConsultationService;
import app.entities.Appointment;
import app.entities.ConsultationSlot;
import app.rest.dto.AppointmentRequest;

@Component
@Path("/api/slots/{slotId}/appointments")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AppointmentController {

	@Autowired
	private ConsultationService consultation;
	

	@POST
	public Response create(@Valid AppointmentRequest request) {
		Appointment a = consultation.bookAppointment(request);
		return Response.status(Response.Status.CREATED).entity(a).build();
	}

	@GET
	public List<Appointment> list(@PathParam("slotId") Long slotId) {
		return consultation.findAppointment(slotId);
	}

	@GET
	@Path("/{appointmentId}")
	public Appointment get(@PathParam("appointmentId") Long appointmentId) {
		return consultation.getAppointment(appointmentId);
	}

	@DELETE
	@Path("/{appointmentId}")
	public Map<String, Boolean> delete(@PathParam("appointmentId") Long appointmentId) {
		consultation.cancelAppointment(appointmentId);
		return Collections.singletonMap("deleted", true);
	}
}