package ma.enset.beneficiaryservice.events;
import ma.enset.beneficiaryservice.enums.PersonType;
public record BeneficiaryCreatedEvent(String id, String nom, String prenom, String rib, PersonType typePersonne) {}
