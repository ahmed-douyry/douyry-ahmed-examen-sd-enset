package ma.enset.transferservice.commands.commands;

import java.math.BigDecimal;
import ma.enset.transferservice.enums.TransferType;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
public record CreateTransferCommand(@TargetAggregateIdentifier String id, String beneficiaryId,
        String sourceRib, BigDecimal amount, String description, TransferType type) {}
