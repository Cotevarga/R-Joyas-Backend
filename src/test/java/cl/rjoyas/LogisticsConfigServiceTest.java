package cl.rjoyas;

import cl.rjoyas.service.LogisticsConfigService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class LogisticsConfigServiceTest {
 @Autowired LogisticsConfigService logistics;

 @Test void seedsAllCommunesAndAppliesCoverageAndGlobalSettings(){
  var initial=logistics.adminConfig();
  assertEquals(346,initial.rates().size());
  var santiago=initial.rates().stream().filter(rate->rate.region().equals("Metropolitana de Santiago")&&rate.commune().equals("Santiago")).findFirst().orElseThrow();
  logistics.updateRate(santiago.id(),new LogisticsConfigService.RateUpdateRequest(BigDecimal.valueOf(4990),true));
  logistics.updateConfig(new LogisticsConfigService.ConfigUpdateRequest(true,true,BigDecimal.valueOf(19),true));
  assertEquals(BigDecimal.valueOf(4990),logistics.quoteShipping("Metropolitana de Santiago","Santiago","DESPACHO"));
  assertEquals(BigDecimal.ZERO,logistics.quoteShipping("Metropolitana de Santiago","Santiago","PAY_ON_RECEIPT"));
  assertEquals(BigDecimal.ZERO,logistics.quoteShipping(null,null,"RETIRO"));

  logistics.updateConfig(new LogisticsConfigService.ConfigUpdateRequest(false,false,BigDecimal.valueOf(19),false));
  assertEquals(BigDecimal.ZERO,logistics.quoteShipping("Metropolitana de Santiago","Santiago","DESPACHO"));
  assertFalse(logistics.publicConfig().vatEnabled());
 }
}
