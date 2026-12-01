package com.meterflow;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTests {

	@Test
	void verifiesModularStructure() {
		ApplicationModules modules = ApplicationModules.of(MeterFlowApplication.class);
		assertThat(modules.stream()).hasSize(8);
		modules.verify();
	}

}
