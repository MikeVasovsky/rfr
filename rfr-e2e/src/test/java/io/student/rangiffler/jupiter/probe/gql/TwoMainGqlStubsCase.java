package io.student.rangiffler.jupiter.probe.gql;

import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.Test;

/**
 * Мишень: два параметра {@link GqlStubs} основного context — ошибка конфигурации.
 */
@ProbeTarget
@UiTest
public class TwoMainGqlStubsCase extends BaseUiTest {

  @Test
  void rejectsTwoMainStubs(GqlStubs first, GqlStubs second) {
  }
}
