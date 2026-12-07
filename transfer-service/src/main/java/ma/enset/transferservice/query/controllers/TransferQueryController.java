package ma.enset.transferservice.query.controllers;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import ma.enset.transferservice.query.entities.Transfer;
import ma.enset.transferservice.query.dto.TransfersResponse;
import ma.enset.transferservice.query.queries.*;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transfers")
public class TransferQueryController {
    private final QueryGateway gateway;
    public TransferQueryController(QueryGateway gateway) { this.gateway=gateway; }

    @GetMapping
    public CompletableFuture<List<Transfer>> all(@RequestParam(required=false) String beneficiaryId) {
        return gateway.query(new GetTransfersQuery(beneficiaryId), ResponseTypes.instanceOf(TransfersResponse.class))
            .thenApply(TransfersResponse::transfers);
    }

    @GetMapping("/{id}")
    public CompletableFuture<ResponseEntity<Transfer>> byId(@PathVariable String id) {
        return gateway.query(new GetTransferByIdQuery(id), ResponseTypes.optionalInstanceOf(Transfer.class))
            .thenApply(ResponseEntity::of);
    }
}
