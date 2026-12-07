package ma.enset.transferservice.commands.controllers;

import java.net.URI;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import jakarta.validation.Valid;
import ma.enset.transferservice.commands.commands.*;
import ma.enset.transferservice.commands.dto.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transfers")
public class TransferCommandController {
    private final CommandGateway gateway;
    public TransferCommandController(CommandGateway gateway) { this.gateway=gateway; }

    @PostMapping
    public CompletableFuture<ResponseEntity<Map<String,String>>> create(@Valid @RequestBody CreateTransferRequest request) {
        String id=UUID.randomUUID().toString();
        return gateway.send(new CreateTransferCommand(id, request.beneficiaryId(), request.sourceRib(),
                request.amount(), request.description(), request.type()))
            .thenApply(result -> ResponseEntity.created(URI.create("/api/transfers/"+id))
                .body(Map.of("id",id,"status","PENDING")));
    }

    @PatchMapping("/{id}/status")
    public CompletableFuture<ResponseEntity<Map<String,String>>> update(@PathVariable String id,
            @Valid @RequestBody UpdateTransferStatusRequest request) {
        return gateway.send(new UpdateTransferStatusCommand(id,request.status()))
            .thenApply(result -> ResponseEntity.ok(Map.of("id",id,"status",request.status().name())));
    }
}
