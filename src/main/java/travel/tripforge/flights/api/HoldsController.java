package travel.tripforge.flights.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import travel.tripforge.flights.holds.Hold;
import travel.tripforge.flights.holds.HoldService;
import travel.tripforge.flights.holds.HoldStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/holds")
public class HoldsController {

    private final HoldService holds;

    public HoldsController(HoldService holds) {
        this.holds = holds;
    }

    public record HoldRequest(
            @NotBlank String bookingId,
            @NotBlank String itemId,
            @NotNull LocalDate date,
            @Min(1) @Max(9) int seats) {
    }

    public record FlightHold(UUID id, String bookingId, String itemId, LocalDate date, int seats,
                             HoldStatus status, Instant expiresAt) {
        static FlightHold of(Hold h) {
            return new FlightHold(h.getId(), h.getBookingId(), h.getItemId(), h.getStartDate(), h.getQuantity(),
                    h.getStatus(), h.getExpiresAt());
        }
    }

    /** Holds seats on a flight for one day until the hold is confirmed, released or expires. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FlightHold place(@Valid @RequestBody HoldRequest request) {
        return FlightHold.of(holds.place(request.bookingId(), request.itemId(), request.date(),
                request.date().plusDays(1), request.seats()));
    }

    @PostMapping("/{id}/confirm")
    public FlightHold confirm(@PathVariable UUID id) {
        return FlightHold.of(holds.confirm(id));
    }

    @DeleteMapping("/{id}")
    public FlightHold release(@PathVariable UUID id) {
        return FlightHold.of(holds.release(id));
    }
}
