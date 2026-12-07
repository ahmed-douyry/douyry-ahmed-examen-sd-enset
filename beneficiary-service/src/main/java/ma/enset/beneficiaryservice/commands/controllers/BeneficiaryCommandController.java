package ma.enset.beneficiaryservice.commands.controllers;
import java.net.URI;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import jakarta.validation.Valid;
import ma.enset.beneficiaryservice.commands.commands.CreateBeneficiaryCommand;
import ma.enset.beneficiaryservice.commands.dto.CreateBeneficiaryRequest;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryCommandController {
    private final CommandGateway gateway;
    public BeneficiaryCommandController(CommandGateway gateway) { this.gateway=gateway; }
    @PostMapping
    public CompletableFuture<ResponseEntity<Map<String,String>>> create(@Valid @RequestBody CreateBeneficiaryRequest request) {
        String id=UUID.randomUUID().toString();
        return gateway.send(new CreateBeneficiaryCommand(id, request.nom(), request.prenom(), request.rib(), request.typePersonne()))
            .thenApply(result -> ResponseEntity.created(URI.create("/api/beneficiaries/"+id))
                .body(Map.of("id", id, "message", "Bénéficiaire créé ; projection de lecture asynchrone")));
    }
}
