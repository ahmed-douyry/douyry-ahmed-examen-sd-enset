package ma.enset.transferservice.commands.aggregates;

import java.math.BigDecimal;
import java.time.Instant;
import ma.enset.transferservice.commands.commands.*;
import ma.enset.transferservice.enums.*;
import ma.enset.transferservice.events.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class TransferAggregate {
    @AggregateIdentifier private String id;
    private String beneficiaryId;
    private String sourceRib;
    private BigDecimal amount;
    private String description;
    private Instant date;
    private TransferType type;
    private TransferStatus status;

    protected TransferAggregate() {}

    @CommandHandler
    public TransferAggregate(CreateTransferCommand command) {
        require(command.id()!=null && !command.id().isBlank(), "Identifiant obligatoire");
        require(command.beneficiaryId()!=null && !command.beneficiaryId().isBlank(), "Bénéficiaire obligatoire");
        require(command.sourceRib()!=null && command.sourceRib().matches("[0-9]{24}")
                && !command.sourceRib().equals("0".repeat(24)), "RIB source invalide");
        require(command.amount()!=null && command.amount().compareTo(new BigDecimal("100"))>0,
                "Le montant doit être strictement supérieur à 100 DH");
        require(command.amount().stripTrailingZeros().scale()<=2, "Deux décimales maximum pour le montant");
        require(command.type()!=null, "Type de virement obligatoire");
        require(command.description()!=null && !command.description().isBlank()
                && command.description().length()<=500, "Description obligatoire (500 caractères maximum)");
        require(hasSufficientBalance(command.sourceRib(), command.amount()),
                "Solde insuffisant : solde simulé de 10000 DH");
        apply(new TransferCreatedEvent(command.id(), command.beneficiaryId().trim(), command.sourceRib(),
                command.amount(), command.description().trim(), Instant.now(), command.type(), TransferStatus.PENDING));
    }

    // POC : simule une réponse REST. Aucun débit ou réservation bancaire réelle.
    private boolean hasSufficientBalance(String sourceRib, BigDecimal requestedAmount) {
        BigDecimal simulatedBalance = new BigDecimal("10000.00");
        return requestedAmount.compareTo(simulatedBalance)<=0;
    }

    @CommandHandler
    public void handle(UpdateTransferStatusCommand command) {
        require(command.status()!=null, "État cible obligatoire");
        require(status==TransferStatus.PENDING && command.status()!=TransferStatus.PENDING,
                "Transition interdite : "+status+" -> "+command.status());
        apply(new TransferStatusUpdatedEvent(id, status, command.status()));
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new CommandExecutionException(message, null, message);
    }

    @EventSourcingHandler
    public void on(TransferCreatedEvent event) {
        id=event.id(); beneficiaryId=event.beneficiaryId(); sourceRib=event.sourceRib();
        amount=event.amount(); description=event.description(); date=event.date();
        type=event.type(); status=event.status();
    }

    @EventSourcingHandler
    public void on(TransferStatusUpdatedEvent event) {
        status=event.status();
    }
}
