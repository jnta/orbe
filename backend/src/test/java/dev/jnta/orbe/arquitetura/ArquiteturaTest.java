package dev.jnta.orbe.arquitetura;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "dev.jnta.orbe", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquiteturaTest {

  @ArchTest
  static final ArchRule dominioESemFrameworks =
      noClasses()
          .that()
          .resideInAPackage("..domain..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "org.springframework..",
              "jakarta..",
              "tools.jackson..",
              "com.fasterxml.jackson..",
              "io.swagger..",
              "java.sql..");

  @ArchTest
  static final ArchRule dominioNaoDependeDeAplicacaoOuAdapters =
      noClasses()
          .that()
          .resideInAPackage("..domain..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("..application..", "..adapter..");

  @ArchTest
  static final ArchRule servicosDeAplicacaoNaoDependemDeAdapters =
      noClasses()
          .that()
          .resideInAPackage("..application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("..adapter..");

  @ArchTest
  static final ArchRule controllersDeEntradaNaoUsamRepositoriosDeSaida =
      noClasses()
          .that()
          .resideInAPackage("..adapter.in..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..adapter.out..");

  @ArchTest
  static final ArchRule todaySoUsaApiPublicaDeTasks =
      noClasses()
          .that()
          .resideInAPackage("dev.jnta.orbe.today..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "dev.jnta.orbe.tasks.application..",
              "dev.jnta.orbe.tasks.domain..",
              "dev.jnta.orbe.tasks.adapter..");

  @ArchTest
  static final ArchRule captureSoUsaApiPublicaDeTasks =
      noClasses()
          .that()
          .resideInAPackage("dev.jnta.orbe.capture..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "dev.jnta.orbe.tasks.application..",
              "dev.jnta.orbe.tasks.domain..",
              "dev.jnta.orbe.tasks.adapter..");

  @ArchTest
  static final ArchRule captureNaoDependeDeToday =
      noClasses()
          .that()
          .resideInAPackage("dev.jnta.orbe.capture..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("dev.jnta.orbe.today..");

  @ArchTest
  static final ArchRule tasksNaoDependeDeTodayNemDeCaptureNemDeStudy =
      noClasses()
          .that()
          .resideInAPackage("dev.jnta.orbe.tasks..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "dev.jnta.orbe.today..", "dev.jnta.orbe.capture..", "dev.jnta.orbe.study..");

  @ArchTest
  static final ArchRule studySoUsaApiPublicaDeTasks =
      noClasses()
          .that()
          .resideInAPackage("dev.jnta.orbe.study..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "dev.jnta.orbe.tasks.application..",
              "dev.jnta.orbe.tasks.domain..",
              "dev.jnta.orbe.tasks.adapter..");

  @ArchTest
  static final ArchRule studyNaoDependeDeTodayNemDeCapture =
      noClasses()
          .that()
          .resideInAPackage("dev.jnta.orbe.study..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("dev.jnta.orbe.today..", "dev.jnta.orbe.capture..");

  @ArchTest
  static final ArchRule captureSoUsaApiPublicaDeStudy =
      noClasses()
          .that()
          .resideInAPackage("dev.jnta.orbe.capture..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "dev.jnta.orbe.study.application..",
              "dev.jnta.orbe.study.domain..",
              "dev.jnta.orbe.study.adapter..");

  @ArchTest
  static final ArchRule todayNaoDependeDeStudy =
      noClasses()
          .that()
          .resideInAPackage("dev.jnta.orbe.today..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("dev.jnta.orbe.study..");

  @ArchTest
  static final ArchRule todayNaoDependeDeCapture =
      noClasses()
          .that()
          .resideInAPackage("dev.jnta.orbe.today..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("dev.jnta.orbe.capture..");
}
