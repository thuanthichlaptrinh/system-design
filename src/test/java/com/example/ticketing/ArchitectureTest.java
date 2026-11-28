package com.example.ticketing;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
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
	private static final String DOMAIN = ROOT + ".domain..";
	private static final String APPLICATION = ROOT + ".application..";
	private static final String ADAPTER = ROOT + ".adapter..";
	private static final String ADAPTER_IN = ROOT + ".adapter.in..";
	private static final String ADAPTER_OUT = ROOT + ".adapter.out..";
	private static final String CONFIG = ROOT + ".config..";

	private final JavaClasses classes = new ClassFileImporter()
			.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
			.importPackages(ROOT);

	@Test
	void domainIsPlainJava() {
		noClasses()
				.that().resideInAPackage(DOMAIN)
				.should().dependOnClassesThat().resideInAnyPackage(
						"org.springframework..", "jakarta..", "org.hibernate..",
						APPLICATION, ADAPTER, CONFIG)
				.allowEmptyShould(true)
				.check(classes);
	}

	/** Chỉ cho phép @Service (stereotype) và @Transactional, xem ADR 001. */
	@Test
	void applicationOnlyUsesStereotypeAndTransactionFromSpring() {
		noClasses()
				.that().resideInAPackage(APPLICATION)
				.should().dependOnClassesThat().resideInAnyPackage(
						"org.springframework..", "jakarta..", "org.hibernate..", ADAPTER, CONFIG)
				.andShould().dependOnClassesThat().resideOutsideOfPackages(
						"java..", DOMAIN, APPLICATION,
						"org.springframework.stereotype..", "org.springframework.transaction.annotation..")
				.allowEmptyShould(true)
				.check(classes);
	}

	@Test
	void incomingAdaptersUseOnlyInputPorts() {
		noClasses()
				.that().resideInAPackage(ADAPTER_IN)
				.should().dependOnClassesThat().resideInAnyPackage(
						ROOT + ".application.service..", ROOT + ".application.port.out..", ADAPTER_OUT)
				.allowEmptyShould(true)
				.check(classes);
	}

	@Test
	void outgoingAdaptersDoNotCallUseCases() {
		noClasses()
				.that().resideInAPackage(ADAPTER_OUT)
				.should().dependOnClassesThat().resideInAnyPackage(
						ROOT + ".application.service..", ROOT + ".application.port.in..", ADAPTER_IN)
				.allowEmptyShould(true)
				.check(classes);
	}

	@Test
	void portsAreInterfacesOrRecords() {
		classes()
				.that().resideInAnyPackage(ROOT + ".application.port..")
				.and().areTopLevelClasses()
				.should().beInterfaces().orShould().beRecords()
				.allowEmptyShould(true)
				.check(classes);
	}

}
