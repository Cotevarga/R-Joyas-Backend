package cl.rjoyas.service;

import cl.rjoyas.config.ChileanCommuneCatalog;
import cl.rjoyas.entity.CommuneShippingRate;
import cl.rjoyas.entity.StoreLogisticsConfig;
import cl.rjoyas.repository.CommuneShippingRateRepository;
import cl.rjoyas.repository.StoreLogisticsConfigRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Set;

@Service
public class LogisticsConfigService implements CommandLineRunner {
 private final StoreLogisticsConfigRepository configs;
 private final CommuneShippingRateRepository rates;
 public LogisticsConfigService(StoreLogisticsConfigRepository configs,CommuneShippingRateRepository rates){this.configs=configs;this.rates=rates;}

 public record RateView(Long id,String region,String commune,BigDecimal shippingCost,boolean enabled){}
 public record PublicConfigView(boolean shippingEnabled,boolean vatEnabled,BigDecimal vatRatePercent,
                                boolean payOnReceiptEnabled,List<RateView> rates){}
 public record AdminConfigView(boolean shippingEnabled,boolean vatEnabled,BigDecimal vatRatePercent,
                               boolean payOnReceiptEnabled,List<RateView> rates){}
 public record ConfigUpdateRequest(boolean shippingEnabled,boolean vatEnabled,BigDecimal vatRatePercent,
                                   boolean payOnReceiptEnabled){}
 public record RateUpdateRequest(BigDecimal shippingCost,boolean enabled){}

 @Override
 @Transactional
 public void run(String... args){
  if(!configs.existsById(1L)){StoreLogisticsConfig config=new StoreLogisticsConfig();config.setId(1L);configs.save(config);}
  Set<String> existing=new HashSet<>();
  rates.findAll().forEach(rate->existing.add(key(rate.getRegion(),rate.getCommune())));
  for(ChileanCommuneCatalog.Commune commune:ChileanCommuneCatalog.all()){
   if(existing.add(key(commune.region(),commune.name()))){
    CommuneShippingRate rate=new CommuneShippingRate();rate.setRegion(commune.region());rate.setCommune(commune.name());
    rate.setShippingCost(BigDecimal.ZERO);rate.setEnabled(false);rates.save(rate);
   }
  }
 }

 @Transactional(readOnly=true)
 public PublicConfigView publicConfig(){
  StoreLogisticsConfig config=config();
  return new PublicConfigView(config.isShippingEnabled(),config.isVatEnabled(),config.getVatRatePercent(),
   config.isPayOnReceiptEnabled(),rateViews());
 }

 @Transactional(readOnly=true)
 public AdminConfigView adminConfig(){
  StoreLogisticsConfig config=config();
  return new AdminConfigView(config.isShippingEnabled(),config.isVatEnabled(),config.getVatRatePercent(),
   config.isPayOnReceiptEnabled(),rateViews());
 }

 @Transactional
 public AdminConfigView updateConfig(ConfigUpdateRequest request){
  if(request.vatRatePercent()==null||request.vatRatePercent().signum()<0||request.vatRatePercent().compareTo(new BigDecimal("100"))>0)
   throw new IllegalArgumentException("La tasa de IVA debe estar entre 0 y 100");
  StoreLogisticsConfig config=config();
  config.setShippingEnabled(request.shippingEnabled());config.setVatEnabled(request.vatEnabled());
  config.setVatRatePercent(request.vatRatePercent());config.setPayOnReceiptEnabled(request.payOnReceiptEnabled());
  configs.save(config);
  return adminConfig();
 }

 @Transactional
 public RateView updateRate(Long id,RateUpdateRequest request){
  if(request.shippingCost()==null||request.shippingCost().signum()<0)
   throw new IllegalArgumentException("La tarifa debe ser un valor no negativo");
  CommuneShippingRate rate=rates.findById(id).orElseThrow(()->new NoSuchElementException("Comuna no encontrada"));
  rate.setShippingCost(request.shippingCost().setScale(0,java.math.RoundingMode.HALF_UP));
  rate.setEnabled(request.enabled());
  return view(rates.save(rate));
 }

 @Transactional(readOnly=true)
 public BigDecimal quoteShipping(String region,String commune,String deliveryMethod){
  String method=deliveryMethod==null?"":deliveryMethod.trim().toUpperCase(Locale.ROOT);
  if("RETIRO".equals(method))return BigDecimal.ZERO;
  if(!"DESPACHO".equals(method)&&!"PAY_ON_RECEIPT".equals(method))
   throw new IllegalArgumentException("Método de entrega inválido");
  if(region==null||commune==null)throw new IllegalArgumentException("Seleccione región y comuna");
  CommuneShippingRate rate=rates.findByRegionIgnoreCaseAndCommuneIgnoreCase(region.trim(),commune.trim())
   .orElseThrow(()->new IllegalArgumentException("La comuna seleccionada no está disponible"));
  StoreLogisticsConfig config=config();
  if("PAY_ON_RECEIPT".equals(method)){
   if(!config.isPayOnReceiptEnabled())throw new IllegalStateException("El envío por pagar no está habilitado");
   if(!rate.isEnabled())throw new IllegalStateException("No hay cobertura configurada para esa comuna");
   return BigDecimal.ZERO;
  }
  if(!config.isShippingEnabled())return BigDecimal.ZERO;
  if(!rate.isEnabled())throw new IllegalStateException("No hay cobertura de despacho para esa comuna");
  return rate.getShippingCost();
 }

 @Transactional(readOnly=true)
 public StoreLogisticsConfig current(){
  return config();
 }

 private StoreLogisticsConfig config(){
  return configs.findById(1L).orElseGet(StoreLogisticsConfig::new);
 }
 private List<RateView> rateViews(){return rates.findAllByOrderByRegionAscCommuneAsc().stream().map(this::view).toList();}
 private RateView view(CommuneShippingRate rate){return new RateView(rate.getId(),rate.getRegion(),rate.getCommune(),rate.getShippingCost(),rate.isEnabled());}
 private String key(String region,String commune){return region.toLowerCase(Locale.ROOT)+"|"+commune.toLowerCase(Locale.ROOT);}
}
