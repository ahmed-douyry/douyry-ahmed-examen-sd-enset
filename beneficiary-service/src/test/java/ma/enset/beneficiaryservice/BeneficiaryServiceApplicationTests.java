package ma.enset.beneficiaryservice;

import ma.enset.beneficiaryservice.commands.commands.CreateBeneficiaryCommand;
import ma.enset.beneficiaryservice.enums.PersonType;
import ma.enset.beneficiaryservice.events.BeneficiaryCreatedEvent;
import ma.enset.beneficiaryservice.query.entities.Beneficiary;
import ma.enset.beneficiaryservice.query.queries.GetBeneficiaryByIdQuery;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.time.Duration;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
class BeneficiaryServiceApplicationTests {
    @Autowired CommandGateway commands;
    @Autowired QueryGateway queries;
    @Autowired EventStore events;

    @Test
    void persistsEventAndProjectsItForQueries() {
        String id=UUID.randomUUID().toString();
        commands.sendAndWait(new CreateBeneficiaryCommand(id, "Douyry", "Ahmed",
                "123456789012345678901234", PersonType.PHYSIQUE));
        assertThat(events.readEvents(id).asStream().toList()).hasSize(1)
            .allSatisfy(event -> assertThat(event.getPayload()).isInstanceOf(BeneficiaryCreatedEvent.class));
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            var result=queries.query(new GetBeneficiaryByIdQuery(id),
                    ResponseTypes.optionalInstanceOf(Beneficiary.class)).join();
            assertThat(result).isPresent();
            assertThat(result.orElseThrow().getNom()).isEqualTo("Douyry");
        });
    }
}
