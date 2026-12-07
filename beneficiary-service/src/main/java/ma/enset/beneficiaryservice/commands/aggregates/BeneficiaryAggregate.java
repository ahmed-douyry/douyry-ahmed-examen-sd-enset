package ma.enset.beneficiaryservice.commands.aggregates;
import ma.enset.beneficiaryservice.commands.commands.CreateBeneficiaryCommand;
import ma.enset.beneficiaryservice.events.BeneficiaryCreatedEvent;
import ma.enset.beneficiaryservice.enums.PersonType;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class BeneficiaryAggregate {
    @AggregateIdentifier
    private String id;
    private String nom;
    private String prenom;
    private String rib;
    private PersonType typePersonne;

    protected BeneficiaryAggregate() {}

    @CommandHandler
    public BeneficiaryAggregate(CreateBeneficiaryCommand command) {
        require(command.id() != null && !command.id().isBlank(), "Identifiant obligatoire");
        require(command.nom() != null && !command.nom().isBlank() && command.nom().length() <= 100, "Nom obligatoire (100 caractères maximum)");
        require(command.prenom() != null && !command.prenom().isBlank() && command.prenom().length() <= 100, "Prénom obligatoire (100 caractères maximum)");
        require(command.typePersonne() != null, "Type de personne obligatoire");
        require(validateRibWithSimulatedService(command.rib()), "RIB invalide : 24 chiffres requis, le RIB tout à zéro est refusé");
        apply(new BeneficiaryCreatedEvent(command.id(), command.nom().trim(),
                command.prenom().trim(), command.rib(), command.typePersonne()));
    }

    // Simulation POC : ne calcule pas la clé bancaire et ne consulte pas de banque.
    private boolean validateRibWithSimulatedService(String rib) {
        return rib != null && rib.matches("[0-9]{24}") && !rib.equals("0".repeat(24));
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new CommandExecutionException(message, null, message);
    }

    @EventSourcingHandler
    public void on(BeneficiaryCreatedEvent event) {
        id = event.id();
        nom = event.nom();
        prenom = event.prenom();
        rib = event.rib();
        typePersonne = event.typePersonne();
    }
}
