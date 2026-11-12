package com.library.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Après validation du token par Spring Security, la gateway transmet l'identité aux services
 * (X-User-Name, X-User-Admin). Les en-têtes envoyés par le client sont toujours supprimés :
 * impossible de se faire passer pour quelqu'un d'autre.
 */
@Component
public class UserHeadersFilter implements GlobalFilter, Ordered {

    static final String USER = "X-User-Name";
    static final String ADMIN = "X-User-Admin";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return ReactiveSecurityContextHolder.getContext()
                .flatMap(ctx -> Mono.justOrEmpty(ctx.getAuthentication()))
                .map(auth -> withUser(exchange, auth))
                .defaultIfEmpty(withoutUser(exchange))
                .flatMap(chain::filter);
    }

    private ServerWebExchange withUser(ServerWebExchange exchange, Authentication auth) {
        if (!(auth.getPrincipal() instanceof Jwt jwt)) {
            return withoutUser(exchange);
        }
        String username = jwt.getClaimAsString("preferred_username");
        boolean admin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return exchange.mutate().request(r -> r.headers(h -> {
            h.remove(USER);
            h.remove(ADMIN);
            if (username != null) {
                h.set(USER, username);
            }
            h.set(ADMIN, String.valueOf(admin));
        })).build();
    }

    private ServerWebExchange withoutUser(ServerWebExchange exchange) {
        return exchange.mutate().request(r -> r.headers(h -> {
            h.remove(USER);
            h.remove(ADMIN);
        })).build();
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
