package ru.schigreva.evently.catalog

import io.grpc.ManagedChannel
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import ru.schigreva.evently.contracts.catalog.CatalogGrpc

@Configuration
class CatalogChannelConfig {
    @Bean(destroyMethod = "shutdown")
    fun catalogChannel(
        @Value("\${catalog.target:localhost:9090}") target: String,
    ): ManagedChannel =
        NettyChannelBuilder
            .forTarget(target)
            .usePlaintext()
            .enableRetry()
            .defaultServiceConfig(
                mapOf(
                    "methodConfig" to
                        listOf(
                            mapOf(
                                "name" to listOf(mapOf("service" to CatalogGrpc.SERVICE_NAME)),
                                "retryPolicy" to
                                    mapOf(
                                        "maxAttempts" to 2.0,
                                        "initialBackoff" to "0.1s",
                                        "maxBackoff" to "0.1s",
                                        "backoffMultiplier" to 1.0,
                                        "retryableStatusCodes" to listOf("UNAVAILABLE"),
                                    ),
                            ),
                        ),
                ),
            ).build()
}
