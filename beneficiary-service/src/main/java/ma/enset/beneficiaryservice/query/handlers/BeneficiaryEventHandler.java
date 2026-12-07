package ma.enset.beneficiaryservice.query.handlers;
import ma.enset.beneficiaryservice.events.BeneficiaryCreatedEvent;
import ma.enset.beneficiaryservice.query.entities.Beneficiary;
import ma.enset.beneficiaryservice.query.repositories.BeneficiaryRepository;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
@Component
@ProcessingGroup("beneficiary-projection")
public class BeneficiaryEventHandler {
    private final BeneficiaryRepository repository;
    public BeneficiaryEventHandler(BeneficiaryRepository repository) { this.repository=repository; }
    @EventHandler
    @Transactional
    public void on(BeneficiaryCreatedEvent event) {
        repository.save(new Beneficiary(event.id(), event.nom(), event.prenom(), event.rib(), event.typePersonne()));
    }
}
