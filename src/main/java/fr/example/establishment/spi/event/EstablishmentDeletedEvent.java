package fr.example.establishment.spi.event;

import org.jmolecules.event.annotation.DomainEvent;
import org.springframework.modulith.NamedInterface;
import org.springframework.modulith.events.Externalized;

import java.util.UUID;

@NamedInterface("establishment-event-spi")
@DomainEvent
@Externalized("establishment-deleted::#{establishmentId()}")
public record EstablishmentDeletedEvent(UUID establishmentId) {
}
