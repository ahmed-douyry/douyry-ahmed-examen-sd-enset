package ma.enset.beneficiaryservice.query.handlers;
import ma.enset.beneficiaryservice.query.dto.BeneficiariesResponse;
import ma.enset.beneficiaryservice.query.entities.Beneficiary;
import ma.enset.beneficiaryservice.query.queries.*;
import ma.enset.beneficiaryservice.query.repositories.BeneficiaryRepository;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
@Component
@Transactional(readOnly=true)
public class BeneficiaryQueryHandler {
    private final BeneficiaryRepository repository;
    public BeneficiaryQueryHandler(BeneficiaryRepository repository) { this.repository=repository; }
    @QueryHandler
    public BeneficiariesResponse handle(GetAllBeneficiariesQuery query) {
        return new BeneficiariesResponse(repository.findAll(Sort.by("nom", "prenom")));
    }
    @QueryHandler
    public Beneficiary handle(GetBeneficiaryByIdQuery query) {
        return repository.findById(query.id()).orElse(null);
    }
}
