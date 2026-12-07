package ma.enset.beneficiaryservice.query.dto;
import java.util.List;
import ma.enset.beneficiaryservice.query.entities.Beneficiary;
// Enveloppe typée : conserve le type des éléments lors du transport JSON via Axon Server.
public record BeneficiariesResponse(List<Beneficiary> beneficiaries) {}
