package ma.enset.transferservice.commands.commands;

import ma.enset.transferservice.enums.TransferStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
public record UpdateTransferStatusCommand(@TargetAggregateIdentifier String id, TransferStatus status) {}
