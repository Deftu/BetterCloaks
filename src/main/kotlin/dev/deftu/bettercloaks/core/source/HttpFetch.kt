package dev.deftu.bettercloaks.core.source

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.ByteBuffer
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionStage
import java.util.concurrent.ExecutionException
import java.util.concurrent.Flow
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

object HttpFetch {
    /**
     * Blocks until the whole body has arrived. Java's own request timeout stops at the headers and its body
     * handlers have no size limit, so a stalled or endless response would otherwise hold the thread or fill the heap.
     */
    @Throws(IOException::class)
    fun send(client: HttpClient, request: HttpRequest, maxBytes: Int, timeout: Duration): HttpResponse<ByteArray> {
        val pending = client.sendAsync(request) { LimitedBody(maxBytes) }
        return try {
            pending.get(timeout.toMillis(), TimeUnit.MILLISECONDS)
        } catch (e: ExecutionException) {
            throw IOException(e)
        } catch (e: TimeoutException) {
            pending.cancel(true)
            throw IOException(e)
        } catch (e: InterruptedException) {
            pending.cancel(true)
            Thread.currentThread().interrupt()
            throw IOException(e)
        }
    }

    private class LimitedBody(private val maxBytes: Int) : HttpResponse.BodySubscriber<ByteArray> {
        private val result = CompletableFuture<ByteArray>()
        private val bytes = ByteArrayOutputStream()
        private var subscription: Flow.Subscription? = null

        override fun getBody(): CompletionStage<ByteArray> = result

        override fun onSubscribe(subscription: Flow.Subscription) {
            this.subscription = subscription
            subscription.request(Long.MAX_VALUE)
        }

        override fun onNext(item: List<ByteBuffer>) {
            for (buffer in item) {
                if (bytes.size() + buffer.remaining() > maxBytes) {
                    subscription?.cancel()
                    result.completeExceptionally(IOException("Response too large"))
                    return
                }

                val chunk = ByteArray(buffer.remaining())
                buffer.get(chunk)
                bytes.write(chunk, 0, chunk.size)
            }
        }

        override fun onError(throwable: Throwable) {
            result.completeExceptionally(throwable)
        }

        override fun onComplete() {
            result.complete(bytes.toByteArray())
        }
    }
}
