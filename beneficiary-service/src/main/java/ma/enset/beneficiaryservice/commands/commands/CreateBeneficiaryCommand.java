package ma.enset.beneficiaryservice.commands.commands;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import ma.enset.beneficiaryservice.enums.PersonType;
public record CreateBeneficiaryCommand(@TargetAggregateIdentifier String id, String nom, String prenom, String rib, PersonType typePersonne) {}
