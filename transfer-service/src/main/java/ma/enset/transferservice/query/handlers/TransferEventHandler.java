package ma.enset.transferservice.query.handlers;

import ma.enset.transferservice.events.*;
import ma.enset.transferservice.query.entities.Transfer;
import ma.enset.transferservice.query.repositories.TransferRepository;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ProcessingGroup("transfer-projection")
public class TransferEventHandler {
    private final TransferRepository repository;
    public TransferEventHandler(TransferRepository repository) { this.repository=repository; }

    @EventHandler
    @Transactional
    public void on(TransferCreatedEvent event) {
        repository.save(new Transfer(event));
    }

    @EventHandler
    @Transactional
    public void on(TransferStatusUpdatedEvent event) {
        Transfer transfer=repository.findById(event.id())
            .orElseThrow(() -> new IllegalStateException("Projection manquante : "+event.id()));
        transfer.setStatus(event.status());
        repository.save(transfer);
    }
}
