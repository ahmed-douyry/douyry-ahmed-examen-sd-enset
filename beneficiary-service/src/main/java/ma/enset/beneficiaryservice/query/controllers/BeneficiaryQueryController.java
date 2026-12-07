package ma.enset.beneficiaryservice.query.controllers;
import java.util.List;
import ma.enset.beneficiaryservice.query.dto.BeneficiariesResponse;
import java.util.concurrent.CompletableFuture;
import ma.enset.beneficiaryservice.query.entities.Beneficiary;
import ma.enset.beneficiaryservice.query.queries.*;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryQueryController {
    private final QueryGateway gateway;
    public BeneficiaryQueryController(QueryGateway gateway) { this.gateway=gateway; }
    @GetMapping
    public CompletableFuture<List<Beneficiary>> all() {
        return gateway.query(new GetAllBeneficiariesQuery(), ResponseTypes.instanceOf(BeneficiariesResponse.class))
            .thenApply(BeneficiariesResponse::beneficiaries);
    }
    @GetMapping("/{id}")
    public CompletableFuture<ResponseEntity<Beneficiary>> byId(@PathVariable String id) {
        return gateway.query(new GetBeneficiaryByIdQuery(id), ResponseTypes.optionalInstanceOf(Beneficiary.class))
            .thenApply(ResponseEntity::of);
    }
}
