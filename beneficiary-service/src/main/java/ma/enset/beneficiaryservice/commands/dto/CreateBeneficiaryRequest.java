package ma.enset.beneficiaryservice.commands.dto;
import jakarta.validation.constraints.*;
import ma.enset.beneficiaryservice.enums.PersonType;
public record CreateBeneficiaryRequest(
    @NotBlank @Size(max=100) String nom,
    @NotBlank @Size(max=100) String prenom,
    @NotBlank String rib,
    @NotNull PersonType typePersonne) {}
