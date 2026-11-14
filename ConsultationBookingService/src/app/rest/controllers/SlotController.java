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
import app.rest.dto.SlotRequest;

@Component
@Path("/api/slots")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SlotController {

	@Autowired
	private ConsultationService consultation;
	

	@POST
	public Response create(@Valid SlotRequest request) {
		ConsultationSlot c = consultation.createSlot(request);
		return Response.status(Response.Status.CREATED).entity(c).build();
	}

	@GET
	public List<ConsultationSlot> list() {
		return consultation.findSlots();
	}

	@GET
	@Path("/{slotId}")
	public ConsultationSlot get(@PathParam("slotId") Long slotId) {
		return consultation.getSlot(slotId);
	}

	@DELETE
	@Path("/{slotId}")
	public Map<String, Boolean> delete(@PathParam("slotId") Long slotId) {
		consultation.deleteSlot(slotId);
		return Collections.singletonMap("deleted", true);
	}
}