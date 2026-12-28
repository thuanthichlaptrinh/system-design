package com.example.ticketing;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

/**
 * Cưỡng chế chiều phụ thuộc trong docs/kien-truc.md.
 *
 * <p>allowEmptyShould(true) chỉ để test qua khi tầng còn rỗng. Khi tầng đã có class,
 * xoá dòng đó để test báo lỗi nếu package bị đổi tên và quy tắc không còn kiểm tra gì.
 */
class ArchitectureTest {

	private static final String ROOT = "com.example.ticketing";
	private static final String WEB = ROOT + ".web..";
	private static final String SERVICE = ROOT + ".service..";
	private static final String REPOSITORY = ROOT + ".repository..";
	private static final String MODEL = ROOT + ".model..";
	private static final String EXCEPTION = ROOT + ".exception..";
	private static final String SECURITY = ROOT + ".security..";
	private static final String CONFIG = ROOT + ".config..";

	private final JavaClasses classes = new ClassFileImporter()
			.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
			.importPackages(ROOT);

	@Test
	void webDoesNotTouchRepositories() {
		noClasses()
				.that().resideInAPackage(WEB)
				.should().dependOnClassesThat().resideInAnyPackage(REPOSITORY, CONFIG)
				.allowEmptyShould(true)
				.check(classes);
	}

	@Test
	void servicesDoNotKnowAboutHttp() {
		noClasses()
				.that().resideInAPackage(SERVICE)
				.should().dependOnClassesThat().resideInAnyPackage(
						WEB, CONFIG, "org.springframework.web..", "org.springframework.http..", "jakarta.servlet..")
				.allowEmptyShould(true)
				.check(classes);
	}

	@Test
	void repositoriesDoNotCallUpperLayers() {
		noClasses()
				.that().resideInAPackage(REPOSITORY)
				.should().dependOnClassesThat().resideInAnyPackage(WEB, SERVICE, SECURITY, CONFIG)
				.allowEmptyShould(true)
				.check(classes);
	}

	/** Model là entity JPA nên được dùng jakarta.persistence, nhưng không dùng Spring. */
	@Test
	void modelAndExceptionsDoNotDependOnOtherLayers() {
		noClasses()
				.that().resideInAnyPackage(MODEL, EXCEPTION)
				.should().dependOnClassesThat().resideInAnyPackage(
						WEB, SERVICE, REPOSITORY, SECURITY, CONFIG, "org.springframework..")
				.allowEmptyShould(true)
				.check(classes);
	}

	/** Ranh giới transaction nằm ở service, xem ADR 001. */
	@Test
	void onlyServicesDeclareTransactions() {
		noClasses()
				.that().resideInAnyPackage(WEB, REPOSITORY)
				.should().dependOnClassesThat().resideInAPackage("org.springframework.transaction.annotation..")
				.allowEmptyShould(true)
				.check(classes);
	}

}
