package com.tradingbot.strategy;

import com.tradingbot.strategy.pkj025.Pkj025Properties;
import com.tradingbot.strategy.pkj025.Pkj025Strategy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class StrategySelectionServiceTest {

    @Autowired StrategySelectionRepository repository;

    StrategyRegistry registry() {
        return new StrategyRegistry(List.of(new Pkj025Strategy(new Pkj025Properties()), new IntradaySignalEngineStrategy()));
    }

    @Test
    void defaultsToIntraday_persistsSelection_survivesRestart_notifiesListeners() {
        List<String> events = new ArrayList<>();
        StaticListableBeanFactory bf = new StaticListableBeanFactory();
        bf.addBean("l", (StrategySwitchListener) (from, to) -> events.add(from + "->" + to));
        StrategySelectionService svc = new StrategySelectionService(repository, registry(),
                bf.getBeanProvider(StrategySwitchListener.class), StrategyIds.INTRADAY);
        assertThat(svc.activeStrategyId()).isEqualTo(StrategyIds.INTRADAY);
        assertThat(registry().descriptors().get(0).id()).isEqualTo(StrategyIds.INTRADAY);
        svc.select(StrategyIds.PKJ_025, "test");
        assertThat(events).containsExactly(StrategyIds.INTRADAY + "->" + StrategyIds.PKJ_025);
        StrategySelectionService restarted = new StrategySelectionService(repository, registry(),
                new StaticListableBeanFactory().getBeanProvider(StrategySwitchListener.class), StrategyIds.INTRADAY);
        assertThat(restarted.activeStrategyId()).isEqualTo(StrategyIds.PKJ_025);
        assertThat(restarted.isIntradayActive()).isFalse();
        svc.select(StrategyIds.PKJ_025, "test");
        assertThat(events).hasSize(1);
        assertThatThrownBy(() -> svc.select("NOPE", "test")).isInstanceOf(IllegalArgumentException.class);
    }
}