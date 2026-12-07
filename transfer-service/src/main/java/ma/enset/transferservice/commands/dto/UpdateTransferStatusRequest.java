package ma.enset.transferservice.commands.dto;

import jakarta.validation.constraints.NotNull;
import ma.enset.transferservice.enums.TransferStatus;
public record UpdateTransferStatusRequest(@NotNull TransferStatus status) {}
