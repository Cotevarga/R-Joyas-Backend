package cl.rjoyas.config;

import cl.rjoyas.entity.AboutContent;
import cl.rjoyas.entity.BlogPost;
import cl.rjoyas.repository.AboutContentRepository;
import cl.rjoyas.repository.BlogPostRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Component
public class ContentDataInitializer implements CommandLineRunner {
 private final AboutContentRepository aboutContent;
 private final BlogPostRepository blogPosts;

 public ContentDataInitializer(AboutContentRepository aboutContent, BlogPostRepository blogPosts) {
  this.aboutContent = aboutContent;
  this.blogPosts = blogPosts;
 }

 @Override
 @Transactional
 public void run(String... args) {
  if (aboutContent.count() == 0) aboutContent.save(defaultAbout());
  if (blogPosts.count() == 0) blogPosts.saveAll(defaultPosts());
 }

 private AboutContent defaultAbout() {
  AboutContent content = new AboutContent();
  content.setHeroTitle("La belleza de la plata, hecha para acompañarte");
  content.setHeroIntro("R Joyas de Plata reúne tradición, diseño y atención cercana en piezas pensadas para momentos que permanecen.");
  content.setHistoryTitle("Una historia trabajada a mano");
  content.setHistoryParagraphOne("La platería forma parte de distintas tradiciones de Chile: desde la reconocida orfebrería mapuche y los oficios desarrollados durante la época colonial, hasta la minería y la artesanía contemporáneas. Cada etapa ha aportado técnicas, símbolos y una relación especial con el metal.");
  content.setHistoryParagraphTwo("En R Joyas valoramos esa herencia y seleccionamos piezas de Plata Nacional Ley 925, elaboradas para acercar la belleza de la plata a la vida cotidiana.");
  content.setQualityTitle("La calidad de la Plata 925");
  content.setQualityParagraphOne("La ley 925 contiene 92,5% de plata pura y 7,5% de otros metales que aportan resistencia para el uso diario. Es una combinación apreciada por su brillo, durabilidad y facilidad de cuidado.");
  content.setQualityParagraphTwo("La plata puede oscurecerse naturalmente y recuperar su lustre con una limpieza adecuada. Suele ser bien tolerada, aunque la sensibilidad depende de cada persona y de la aleación de cada pieza; si tu piel reacciona a ciertos metales, consúltanos antes de elegir.");
  content.setPassionTitle("El mejor regalo es elegir con sentido");
  content.setPassionParagraphOne("Rodrigo González y el equipo de R Joyas de Plata creen que una joya puede guardar una historia. Por eso seleccionamos piezas auténticas, accesibles y significativas para celebrar cumpleaños, aniversarios, nuevos comienzos y esos momentos que merecen quedarse.");
  content.setPassionParagraphTwo("Nos mueve ofrecer atención cercana, orientación honesta y una garantía real según las condiciones de compra. Queremos que cada persona encuentre una pieza que disfrute hoy y conserve con cariño.");
  content.setQuote("El mejor regalo");
  return content;
 }

 private List<BlogPost> defaultPosts() {
  return List.of(
   post("cuidados-diarios-plata-925", "Cuidados diarios de tus joyas de Plata 925", "Cuidado diario",
    "Pequeños hábitos ayudan a proteger el brillo y el acabado de cada pieza.",
    "## Guárdalas por separado\nUsa bolsas individuales herméticas o un joyero forrado para reducir el contacto con el aire y evitar rayas entre piezas. Asegúrate de que estén limpias y secas antes de guardarlas.\n\n## Evita el contacto con químicos\nPonte las joyas después del perfume y las cremas. Retíralas antes de usar cloro, productos de limpieza o de entrar a piscinas y aguas termales.\n\n## Después de usarlas\nPásales suavemente un paño limpio y seco. La humedad, el sudor y algunos productos cosméticos pueden acelerar el oscurecimiento natural de la plata."),
   post("limpieza-segura-en-casa", "Limpieza paso a paso en casa", "Limpieza",
    "Una rutina sencilla y suave para recuperar el aspecto de tus piezas.",
    "## 1. Prepara una solución suave\nMezcla agua tibia con unas gotas de jabón neutro. No uses agua hirviendo ni mezclas caseras ácidas.\n\n## 2. Limpia sin frotar con fuerza\nUsa un cepillo de cerdas ultra suaves para retirar residuos, especialmente en uniones. Si la joya tiene piedras, perlas o un acabado especial, consulta antes con un profesional.\n\n## 3. Enjuaga y seca\nEnjuaga con agua limpia y seca de inmediato con un paño de microfibra suave. No guardes la pieza mientras esté húmeda."),
   post("productos-profesionales-para-plata", "Paños y productos profesionales de limpieza", "Productos",
    "Elige productos formulados para plata y sigue siempre sus indicaciones.",
    "## Paños lustradores\nLos paños impregnados para plata son prácticos para retirar opacidad superficial. Úsalos con movimientos suaves y sin aplicar presión excesiva.\n\n## Líquidos limpiaplata\nUtiliza únicamente líquidos certificados para joyería y respeta el tiempo indicado por el fabricante. Si la etiqueta permite inmersión, hazla breve (por ejemplo, 5 a 10 segundos), enjuaga bien y seca inmediatamente.\n\n## Cuándo evitar inmersiones\nNo sumerjas piezas envejecidas, rodinadas, pegadas o con piedras naturales y perlas salvo que el fabricante lo autorice. Un limpiador abrasivo puede dañar engastes y acabados."),
   post("mitos-limpieza-plata", "Mitos vs. realidad sobre limpiar joyas", "Mitos y realidad",
    "Tres consejos populares que conviene revisar antes de probarlos en casa.",
    "## Mito: Limpiar con pasta de dientes\nFalso y potencialmente dañino. Muchas pastas contienen abrasivos que pueden rayar microscópicamente la superficie y quitarle brillo a la plata.\n\n## Mito: Bicarbonato con limón o vinagre directo\nPrecaución. Las mezclas ácidas y abrasivas pueden afectar engastes, piedras, perlas o acabados rodinados. No son un método universal ni controlado.\n\n## Mito: La plata pura no se oscurece\nFalso. La plata 925 puede oscurecerse al reaccionar con compuestos de azufre del ambiente o con condiciones de uso. El cambio es natural, pero no demuestra por sí solo la autenticidad; para eso se requiere una evaluación adecuada.")
  );
 }

 private BlogPost post(String slug, String title, String category, String excerpt, String content) {
  BlogPost post = new BlogPost();
  post.setSlug(slug);
  post.setTitle(title);
  post.setCategory(category);
  post.setExcerpt(excerpt);
  post.setContent(content);
  post.setPublished(true);
  return post;
 }
}
