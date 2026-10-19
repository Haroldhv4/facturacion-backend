package ec.com.prograwebs.facturacion.sri.infrastructure;

import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;

/** Cancels before allocating an oversized response body, including chunked responses. */
final class LimitedBodySubscriber implements HttpResponse.BodySubscriber<byte[]> {
    private final HttpResponse.BodySubscriber<byte[]> delegate=HttpResponse.BodySubscribers.ofByteArray();
    private final long limit;
    private long received;
    private Flow.Subscription subscription;
    LimitedBodySubscriber(long limit) { this.limit=limit; }
    public CompletionStage<byte[]> getBody() { return delegate.getBody(); }
    public void onSubscribe(Flow.Subscription subscription) { this.subscription=subscription;delegate.onSubscribe(subscription); }
    public void onNext(List<ByteBuffer> buffers) {
        for (var buffer:buffers) received+=buffer.remaining();
        if (received>limit) { subscription.cancel();delegate.onError(new IllegalStateException("SRI response exceeds limit")); }
        else delegate.onNext(buffers);
    }
    public void onError(Throwable error) { delegate.onError(error); }
    public void onComplete() { delegate.onComplete(); }
}
