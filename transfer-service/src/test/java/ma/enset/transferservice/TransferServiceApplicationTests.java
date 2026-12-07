package ma.enset.transferservice;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.stream.Stream;
import ma.enset.transferservice.commands.aggregates.TransferAggregate;
import ma.enset.transferservice.commands.commands.*;
import ma.enset.transferservice.enums.*;
import ma.enset.transferservice.events.*;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import static org.axonframework.test.matchers.Matchers.*;

class TransferServiceApplicationTests {
    private final AggregateTestFixture<TransferAggregate> fixture=new AggregateTestFixture<>(TransferAggregate.class);
    private static final String RIB="123456789012345678901234";

    private CreateTransferCommand command(BigDecimal amount, TransferType type) {
        return new CreateTransferCommand("t-1","b-1",RIB,amount,"Virement de test",type);
    }
    private TransferCreatedEvent created() {
        return new TransferCreatedEvent("t-1","b-1",RIB,new BigDecimal("500.00"),
                "Virement de test",Instant.parse("2026-12-07T10:00:00Z"),
                TransferType.NORMAL,TransferStatus.PENDING);
    }

    @ParameterizedTest
    @EnumSource(TransferType.class)
    void createsPendingTransfer(TransferType type) {
        fixture.givenNoPriorActivity().when(command(new BigDecimal("500.00"),type))
            .expectSuccessfulHandlerExecution()
            .expectEventsMatching(payloadsMatching(exactSequenceOf(matches(
                (TransferCreatedEvent e) -> e.id().equals("t-1") && e.beneficiaryId().equals("b-1")
                    && e.amount().compareTo(new BigDecimal("500"))==0 && e.status()==TransferStatus.PENDING
                    && e.type()==type && e.date()!=null))));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings={"-10","0","99.99","100","10000.01","100.001"})
    void rejectsInvalidAmountWithoutEvents(String value) {
        fixture.givenNoPriorActivity()
            .when(command(value==null ? null : new BigDecimal(value),TransferType.NORMAL))
            .expectException(CommandExecutionException.class).expectNoEvents();
    }

    @ParameterizedTest
    @ValueSource(strings={"100.01","10000.00"})
    void acceptsBoundaryAmounts(String value) {
        fixture.givenNoPriorActivity().when(command(new BigDecimal(value),TransferType.NORMAL))
            .expectSuccessfulHandlerExecution()
            .expectEventsMatching(payloadsMatching(exactSequenceOf(matches(
                (TransferCreatedEvent e) -> e.amount().compareTo(new BigDecimal(value))==0))));
    }

    static Stream<Arguments> transitions() {
        return Stream.of(TransferStatus.values()).flatMap(from ->
                Stream.of(TransferStatus.values()).map(to -> Arguments.of(from,to)));
    }

    @ParameterizedTest(name="{0} -> {1}")
    @MethodSource("transitions")
    void enforcesAllTransitionsAndReplaysState(TransferStatus from, TransferStatus to) {
        if (from==TransferStatus.PENDING) fixture.given(created());
        else fixture.given(created(),new TransferStatusUpdatedEvent("t-1",TransferStatus.PENDING,from));
        var result=fixture.when(new UpdateTransferStatusCommand("t-1",to));
        if (from==TransferStatus.PENDING && to!=TransferStatus.PENDING) {
            result.expectSuccessfulHandlerExecution()
                .expectEvents(new TransferStatusUpdatedEvent("t-1",from,to));
        } else {
            result.expectException(CommandExecutionException.class).expectNoEvents();
        }
    }

    @Test
    void rejectsMissingStatus() {
        fixture.given(created()).when(new UpdateTransferStatusCommand("t-1",null))
            .expectException(CommandExecutionException.class).expectNoEvents();
    }

    @Test
    void rejectsMissingType() {
        fixture.givenNoPriorActivity().when(command(new BigDecimal("500"),null))
            .expectException(CommandExecutionException.class).expectNoEvents();
    }

    @Test
    void rejectsMissingBeneficiary() {
        fixture.givenNoPriorActivity().when(new CreateTransferCommand("t-1"," ",RIB,
                new BigDecimal("500"),"Test",TransferType.NORMAL))
            .expectException(CommandExecutionException.class).expectNoEvents();
    }

    @Test
    void rejectsInvalidSourceRib() {
        fixture.givenNoPriorActivity().when(new CreateTransferCommand("t-1","b-1","123",
                new BigDecimal("500"),"Test",TransferType.NORMAL))
            .expectException(CommandExecutionException.class).expectNoEvents();
    }
}
