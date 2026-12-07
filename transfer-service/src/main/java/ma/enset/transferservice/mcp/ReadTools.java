package ma.enset.transferservice.mcp;
import java.util.List;
import java.util.concurrent.TimeUnit;
import ma.enset.transferservice.query.entities.Transfer;
import ma.enset.transferservice.query.dto.TransfersResponse;
import ma.enset.transferservice.query.queries.*;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;
@Component
public class ReadTools {
    private final QueryGateway gateway;
    public ReadTools(QueryGateway gateway) { this.gateway=gateway; }
    @Tool(description="Lister les transfers enregistrés, en lecture seule")
    public List<Transfer> listTransfers() {
        return gateway.query(new GetTransfersQuery(null), ResponseTypes.instanceOf(TransfersResponse.class))
            .orTimeout(10, TimeUnit.SECONDS).join().transfers();
    }
    @Tool(description="Consulter un transfer par son identifiant exact ; retourne null si absent")
    public Transfer getTransferById(String id) {
        return gateway.query(new GetTransferByIdQuery(id), ResponseTypes.optionalInstanceOf(Transfer.class))
            .orTimeout(10, TimeUnit.SECONDS).join().orElse(null);
    }

    @Tool(description="Consulter les virements d'un bénéficiaire par son identifiant exact")
    public List<Transfer> getTransfersByBeneficiary(String beneficiaryId) {
        return gateway.query(new GetTransfersQuery(beneficiaryId), ResponseTypes.instanceOf(TransfersResponse.class))
            .orTimeout(10, TimeUnit.SECONDS).join().transfers();
    }

}
