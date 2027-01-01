package com.patika.atm.service.transaction;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.patika.atm.domain.enums.TransactionType;
import com.patika.atm.exception.BusinessException;
import com.patika.atm.exception.ErrorCode;

/**
 * Factory that maps each {@link TransactionType} to its strategy bean. Spring injects all
 * strategies, so adding a new one is enough to register it.
 */
@Component
public class TransactionStrategyFactory {

    private final Map<TransactionType, TransactionStrategy> strategies;

    public TransactionStrategyFactory(List<TransactionStrategy> strategyList) {
        this.strategies = strategyList.stream().collect(Collectors.toMap(
                TransactionStrategy::type,
                Function.identity(),
                (first, second) -> {
                    throw new IllegalStateException("Duplicate strategy for " + first.type());
                },
                () -> new EnumMap<>(TransactionType.class)));

        Arrays.stream(TransactionType.values())
                .filter(type -> !strategies.containsKey(type))
                .findFirst()
                .ifPresent(type -> {
                    throw new IllegalStateException("No transaction strategy registered for " + type);
                });
    }

    public TransactionStrategy get(TransactionType type) {
        return java.util.Optional.ofNullable(strategies.get(type))
                .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION,
                        "Desteklenmeyen işlem türü: " + type));
    }
}
