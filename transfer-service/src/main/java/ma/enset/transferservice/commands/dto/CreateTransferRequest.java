package ma.enset.transferservice.commands.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;
import ma.enset.transferservice.enums.TransferType;
public record CreateTransferRequest(
        @NotBlank String beneficiaryId,
        @NotBlank String sourceRib,
        @NotNull @Digits(integer=17, fraction=2) BigDecimal amount,
        @NotBlank @Size(max=500) String description,
        @NotNull TransferType type) {}
