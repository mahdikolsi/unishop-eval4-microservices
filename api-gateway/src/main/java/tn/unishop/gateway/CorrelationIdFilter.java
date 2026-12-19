package tn.unishop.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import java.util.UUID;

/** Préoccupation transverse centralisée : identifiant de corrélation propagé aux services et journalisation des accès. */
@Component
public class CorrelationIdFilter implements GlobalFilter, Ordered {
    public static final String HEADER = "X-Correlation-Id";
    private static final Logger LOG = LoggerFactory.getLogger(CorrelationIdFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String id = exchange.getRequest().getHeaders().getFirst(HEADER);
        String cid = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id;
        ServerHttpRequest req = exchange.getRequest().mutate().header(HEADER, cid).build();
        exchange.getResponse().getHeaders().set(HEADER, cid);
        long t0 = System.currentTimeMillis();
        return chain.filter(exchange.mutate().request(req).build()).doFinally(s ->
                LOG.info("{} {} -> {} ({} ms) cid={}", req.getMethod(), req.getURI().getPath(),
                        exchange.getResponse().getStatusCode(), System.currentTimeMillis() - t0, cid));
    }

    @Override public int getOrder() { return Ordered.HIGHEST_PRECEDENCE; }
}
