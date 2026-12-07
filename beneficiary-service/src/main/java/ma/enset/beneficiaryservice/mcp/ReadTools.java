package ma.enset.beneficiaryservice.mcp;
import java.util.List;
import java.util.concurrent.TimeUnit;
import ma.enset.beneficiaryservice.query.entities.Beneficiary;
import ma.enset.beneficiaryservice.query.dto.BeneficiariesResponse;
import ma.enset.beneficiaryservice.query.queries.*;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;
@Component
public class ReadTools {
    private final QueryGateway gateway;
    public ReadTools(QueryGateway gateway) { this.gateway=gateway; }
    @Tool(description="Lister les beneficiaries enregistrés, en lecture seule")
    public List<Beneficiary> listBeneficiaries() {
        return gateway.query(new GetAllBeneficiariesQuery(), ResponseTypes.instanceOf(BeneficiariesResponse.class))
            .orTimeout(10, TimeUnit.SECONDS).join().beneficiaries();
    }
    @Tool(description="Consulter un beneficiary par son identifiant exact ; retourne null si absent")
    public Beneficiary getBeneficiaryById(String id) {
        return gateway.query(new GetBeneficiaryByIdQuery(id), ResponseTypes.optionalInstanceOf(Beneficiary.class))
            .orTimeout(10, TimeUnit.SECONDS).join().orElse(null);
    }

}
