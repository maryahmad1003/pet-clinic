package com.petclinic.app.repository;

import com.petclinic.app.domain.Animal;
import com.petclinic.app.domain.Clinique;
import com.petclinic.app.domain.Medecin;
import com.petclinic.app.domain.RendezVous;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Pageable;
import org.springframework.data.r2dbc.convert.R2dbcConverter;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.data.r2dbc.dialect.R2dbcDialect;
import org.springframework.data.relational.core.query.Criteria;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Spring Data R2DBC custom repository implementation for the RendezVous entity.
 */
@SuppressWarnings("unused")
class RendezVousRepositoryInternalImpl extends AbstractR2dbcRepository<RendezVous, Long> implements RendezVousRepositoryInternal {

    private static final String SELECT_WITH_RELATIONS_SQL =
        "SELECT e.* FROM rendez_vous e" +
        " LEFT JOIN animal animal ON e.animal_id = animal.id" +
        " LEFT JOIN medecin medecin ON e.medecin_id = medecin.id" +
        " LEFT JOIN clinique clinique ON e.clinique_id = clinique.id";

    // The clients sort by the related entity display field, with the entity id as secondary sort.
    private static final Map<String, String> SORT_COLUMNS = Map.ofEntries(
        Map.entry("id", "e.id"),
        Map.entry("date", "e.date"),
        Map.entry("heure", "e.heure"),
        Map.entry("motif", "e.motif"),
        Map.entry("animal.id", "animal.id"),
        Map.entry("animal.nom", "animal.nom"),
        Map.entry("medecin.id", "medecin.id"),
        Map.entry("medecin.nom", "medecin.nom"),
        Map.entry("clinique.id", "clinique.id"),
        Map.entry("clinique.nom", "clinique.nom")
    );

    public RendezVousRepositoryInternalImpl(R2dbcEntityTemplate template, R2dbcConverter converter, R2dbcDialect dialect) {
        super(RendezVous.class, template, converter, dialect);
    }

    @Override
    protected String selectWithRelationsSql() {
        return SELECT_WITH_RELATIONS_SQL;
    }

    @Override
    protected Map<String, String> sortColumns() {
        return SORT_COLUMNS;
    }

    @Override
    public Flux<RendezVous> findAllByDate(LocalDate date, Pageable pageable) {
        if (
            pageable != null &&
            pageable
                .getSort()
                .stream()
                .anyMatch(order -> order.getProperty().contains("."))
        ) {
            return findAllByRelationshipSort(pageable, "e.date = :date", Map.of("date", date));
        }
        return findAllBy(Criteria.where("date").is(date), pageable);
    }

    @Override
    public Mono<Long> countAllByDate(LocalDate date) {
        return countBy(Criteria.where("date").is(date));
    }

    @Override
    public Flux<RendezVous> findAllBySearch(String term, Pageable pageable) {
        return searchAcrossFields(term, null, pageable);
    }

    @Override
    public Mono<Long> countAllBySearch(String term) {
        return countAcrossFields(term, null);
    }

    @Override
    public Flux<RendezVous> findAllByDateAndSearch(LocalDate date, String term, Pageable pageable) {
        return searchAcrossFields(term, date, pageable);
    }

    @Override
    public Mono<Long> countAllByDateAndSearch(LocalDate date, String term) {
        return countAcrossFields(term, date);
    }

    private Flux<RendezVous> searchAcrossFields(String term, LocalDate date, Pageable pageable) {
        String normalizedTerm = term.trim().toLowerCase(Locale.ROOT);
        String pattern = "%" + normalizedTerm + "%";
        Long identifier = numericIdentifier(normalizedTerm);
        String sql = "SELECT e.* " + searchFromSql() + searchWhereSql(date != null, identifier != null) + sortSql(pageable);
        if (pageable.isPaged()) {
            sql += " LIMIT " + pageable.getPageSize() + " OFFSET " + pageable.getOffset();
        }
        var statement = db.sql(sql).bind("pattern", pattern);
        if (date != null) {
            statement = statement.bind("date", date);
        }
        if (identifier != null) {
            statement = statement.bind("id", identifier);
        }
        return statement
            .map((row, metadata) -> template.getConverter().read(RendezVous.class, row, metadata))
            .all()
            .collectList()
            .flatMap(this::populateRelationships)
            .flatMapMany(Flux::fromIterable);
    }

    private Mono<Long> countAcrossFields(String term, LocalDate date) {
        String normalizedTerm = term.trim().toLowerCase(Locale.ROOT);
        Long identifier = numericIdentifier(normalizedTerm);
        var statement = db
            .sql("SELECT COUNT(*) " + searchFromSql() + searchWhereSql(date != null, identifier != null))
            .bind("pattern", "%" + normalizedTerm + "%");
        if (date != null) {
            statement = statement.bind("date", date);
        }
        if (identifier != null) {
            statement = statement.bind("id", identifier);
        }
        return statement.map((row, metadata) -> row.get(0, Long.class)).one();
    }

    private String searchFromSql() {
        return (
            "FROM rendez_vous e" +
            " LEFT JOIN animal animal ON e.animal_id = animal.id" +
            " LEFT JOIN client client ON animal.client_id = client.id" +
            " LEFT JOIN medecin medecin ON e.medecin_id = medecin.id" +
            " LEFT JOIN clinique clinique ON e.clinique_id = clinique.id"
        );
    }

    private String searchWhereSql(boolean filterByDate, boolean searchById) {
        String where =
            " WHERE (LOWER(COALESCE(e.motif, '')) LIKE :pattern" +
            " OR LOWER(COALESCE(e.heure, '')) LIKE :pattern" +
            " OR CAST(e.date AS CHAR) LIKE :pattern" +
            " OR LOWER(COALESCE(animal.nom, '')) LIKE :pattern" +
            " OR LOWER(COALESCE(animal.espece, '')) LIKE :pattern" +
            " OR LOWER(COALESCE(client.nom, '')) LIKE :pattern" +
            " OR LOWER(COALESCE(client.prenom, '')) LIKE :pattern" +
            " OR LOWER(COALESCE(medecin.nom, '')) LIKE :pattern" +
            " OR LOWER(COALESCE(medecin.prenom, '')) LIKE :pattern" +
            " OR LOWER(COALESCE(medecin.specialite, '')) LIKE :pattern" +
            " OR LOWER(COALESCE(medecin.email, '')) LIKE :pattern" +
            " OR LOWER(COALESCE(clinique.nom, '')) LIKE :pattern" +
            " OR LOWER(COALESCE(clinique.adresse, '')) LIKE :pattern" +
            " OR LOWER(COALESCE(clinique.telephone, '')) LIKE :pattern";
        if (searchById) {
            where += " OR e.id = :id";
        }
        where += ")";
        if (filterByDate) {
            where += " AND e.date = :date";
        }
        return where;
    }

    private String sortSql(Pageable pageable) {
        String orderBy = pageable
            .getSort()
            .stream()
            .map(order -> {
                String column = SORT_COLUMNS.get(order.getProperty());
                if (column == null) {
                    throw new IllegalArgumentException("Cannot sort by '%s'".formatted(order.getProperty()));
                }
                return column + (order.isAscending() ? " ASC" : " DESC");
            })
            .collect(java.util.stream.Collectors.joining(", "));
        if (orderBy.isEmpty()) {
            orderBy = "e.date ASC, e.heure ASC, e.id ASC";
        }
        return " ORDER BY " + orderBy;
    }

    private Long numericIdentifier(String term) {
        if (!term.chars().allMatch(Character::isDigit)) {
            return null;
        }
        try {
            return Long.valueOf(term);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    @Override
    protected Mono<List<RendezVous>> populateRelationships(List<RendezVous> entities) {
        return Mono.just(entities)
            .flatMap(populated -> populate(populated, RendezVous::getAnimalId, Animal.class, Animal::getId, RendezVous::setAnimal))
            .flatMap(populated -> populate(populated, RendezVous::getMedecinId, Medecin.class, Medecin::getId, RendezVous::setMedecin))
            .flatMap(populated -> populate(populated, RendezVous::getCliniqueId, Clinique.class, Clinique::getId, RendezVous::setClinique));
    }
}
