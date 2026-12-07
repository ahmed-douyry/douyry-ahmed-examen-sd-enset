package ma.enset.transferservice.events;

import java.math.BigDecimal;
import java.time.Instant;
import ma.enset.transferservice.enums.*;
public record TransferCreatedEvent(String id, String beneficiaryId, String sourceRib,
        BigDecimal amount, String description, Instant date, TransferType type, TransferStatus status) {}
