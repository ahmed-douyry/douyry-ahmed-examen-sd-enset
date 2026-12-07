package ma.enset.transferservice.query.handlers;

import ma.enset.transferservice.query.entities.Transfer;
import ma.enset.transferservice.query.dto.TransfersResponse;
import ma.enset.transferservice.query.queries.*;
import ma.enset.transferservice.query.repositories.TransferRepository;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly=true)
public class TransferQueryHandler {
    private final TransferRepository repository;
    public TransferQueryHandler(TransferRepository repository) { this.repository=repository; }

    @QueryHandler
    public TransfersResponse handle(GetTransfersQuery query) {
        return new TransfersResponse(query.beneficiaryId()==null || query.beneficiaryId().isBlank()
            ? repository.findAll(Sort.by(Sort.Direction.DESC, "date"))
            : repository.findByBeneficiaryIdOrderByDateDesc(query.beneficiaryId()));
    }

    @QueryHandler
    public Transfer handle(GetTransferByIdQuery query) {
        return repository.findById(query.id()).orElse(null);
    }
}
