package ma.enset.transferservice.events;

import ma.enset.transferservice.enums.TransferStatus;
public record TransferStatusUpdatedEvent(String id, TransferStatus previousStatus, TransferStatus status) {}
