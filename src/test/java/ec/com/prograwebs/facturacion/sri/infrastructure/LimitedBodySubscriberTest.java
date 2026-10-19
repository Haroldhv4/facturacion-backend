package ec.com.prograwebs.facturacion.sri.infrastructure;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.Flow;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LimitedBodySubscriberTest {
    @Test void chunkedResponseOverLimitCancelsBeforeAccumulatingMoreBytes() {
        var subscriber=new LimitedBodySubscriber(4);
        var subscription=mock(Flow.Subscription.class);
        subscriber.onSubscribe(subscription);
        subscriber.onNext(List.of(ByteBuffer.wrap(new byte[]{1,2,3})));
        subscriber.onNext(List.of(ByteBuffer.wrap(new byte[]{4,5})));
        verify(subscription).cancel();
        assertTrue(subscriber.getBody().toCompletableFuture().isCompletedExceptionally());
    }
    @Test void responseAtLimitCompletesIntact() {
        var subscriber=new LimitedBodySubscriber(3);
        subscriber.onSubscribe(mock(Flow.Subscription.class));
        subscriber.onNext(List.of(ByteBuffer.wrap(new byte[]{1}),ByteBuffer.wrap(new byte[]{2,3})));
        subscriber.onComplete();
        assertArrayEquals(new byte[]{1,2,3},subscriber.getBody().toCompletableFuture().join());
    }
}
