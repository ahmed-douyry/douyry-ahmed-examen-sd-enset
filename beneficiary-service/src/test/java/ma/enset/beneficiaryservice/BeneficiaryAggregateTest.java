package ma.enset.beneficiaryservice;

import ma.enset.beneficiaryservice.commands.aggregates.BeneficiaryAggregate;
import ma.enset.beneficiaryservice.commands.commands.CreateBeneficiaryCommand;
import ma.enset.beneficiaryservice.events.BeneficiaryCreatedEvent;
import ma.enset.beneficiaryservice.enums.PersonType;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class BeneficiaryAggregateTest {
    private final AggregateTestFixture<BeneficiaryAggregate> fixture =
            new AggregateTestFixture<>(BeneficiaryAggregate.class);
    private static final String RIB = "123456789012345678901234";

    @ParameterizedTest
    @EnumSource(PersonType.class)
    void createsBeneficiary(PersonType type) {
        fixture.givenNoPriorActivity()
            .when(new CreateBeneficiaryCommand("b-1", " Douyry ", " Ahmed ", RIB, type))
            .expectSuccessfulHandlerExecution()
            .expectEvents(new BeneficiaryCreatedEvent("b-1", "Douyry", "Ahmed", RIB, type));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings={"123", "12345678901234567890123A", "000000000000000000000000", "1234567890123456789012345"})
    void rejectsInvalidRibWithoutEvent(String rib) {
        fixture.givenNoPriorActivity()
            .when(new CreateBeneficiaryCommand("b-1", "Douyry", "Ahmed", rib, PersonType.PHYSIQUE))
            .expectException(CommandExecutionException.class)
            .expectNoEvents();
    }

    @Test
    void rejectsBlankNameWithoutEvent() {
        fixture.givenNoPriorActivity()
            .when(new CreateBeneficiaryCommand("b-1", " ", "Ahmed", RIB, PersonType.PHYSIQUE))
            .expectException(CommandExecutionException.class).expectNoEvents();
    }

    @Test
    void rejectsMissingPersonTypeWithoutEvent() {
        fixture.givenNoPriorActivity()
            .when(new CreateBeneficiaryCommand("b-1", "Douyry", "Ahmed", RIB, null))
            .expectException(CommandExecutionException.class).expectNoEvents();
    }

}
