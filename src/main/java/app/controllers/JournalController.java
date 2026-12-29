package app.controllers;

import app.controllers.generics.AbstractController;
import app.dtos.journal.JournalEntryRequestDTO;
import app.dtos.journal.JournalRequestDTO;
import app.dtos.journal.JournalResponseDTO;
import app.entities.Journal;
import app.mappers.JournalMapper;
import app.services.JournalService;
import io.javalin.apibuilder.EndpointGroup;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

import java.util.List;

import static io.javalin.apibuilder.ApiBuilder.delete;
import static io.javalin.apibuilder.ApiBuilder.get;
import static io.javalin.apibuilder.ApiBuilder.post;
import static io.javalin.apibuilder.ApiBuilder.put;

public class JournalController extends AbstractController<JournalRequestDTO, JournalResponseDTO, Journal, Integer> implements EndpointGroup {

    // ===== Dependencies =====

    private final JournalService journalService;
    private final JournalMapper journalMapper;

    // ===== Constructor =====

    public JournalController(JournalService journalService, JournalMapper journalMapper) {
        this.journalService = journalService;
        this.journalMapper = journalMapper;
    }

    // ===== Request Handling =====

    @Override
    protected JournalRequestDTO parseBody(Context ctx) {
        return ctx.bodyValidator(JournalRequestDTO.class)
                .check(req -> req.title() != null && !req.title().isBlank(), "Title cannot be blank")
                .get();
    }

    private JournalEntryRequestDTO parseEntryBody(Context ctx) {
        return ctx.bodyValidator(JournalEntryRequestDTO.class)
                .check(req -> req.content() != null && !req.content().isBlank(), "Content cannot be blank")
                .get();
    }

    private Integer parseEntryId(Context ctx) {
        return ctx.pathParamAsClass("entryId", Integer.class)
                .check(i -> i > 0, "Entry ID must be a positive integer")
                .get();
    }

    // ===== Entity Operations =====

    @Override
    protected Journal createEntity(JournalRequestDTO dto, Integer userId) {
        return journalService.createJournal(dto, userId);
    }

    @Override
    protected Journal fetchEntityById(Integer journalId, Integer userId) {
        return journalService.getById(journalId, userId);
    }

    @Override
    protected List<Journal> fetchAllByUserId(Integer userId) {
        return journalService.getAllById(userId);
    }

    @Override
    protected Journal updateEntity(Integer journalId, JournalRequestDTO dto, Integer userId) {
        return journalService.update(journalId, dto, userId);
    }

    @Override
    protected void deleteEntity(Integer journalId, Integer userId) {
        journalService.delete(journalId, userId);
    }

    @Override
    protected Journal getRandom(Integer userId) {
        return journalService.getRandom(userId);
    }

    // ===== Response Mapping =====

    @Override
    protected JournalResponseDTO mapToResponse(Journal entity) {
        return journalMapper.toResponseDTO(entity);
    }

    // The list of journals leaves out the entries: an overview only needs the count
    @Override
    public void getAllById(Context ctx) {
        Integer userId = getUserIdOrThrow(ctx);

        List<JournalResponseDTO> summaries = fetchAllByUserId(userId).stream()
                .map(journalMapper::toSummaryDTO)
                .toList();

        ctx.status(HttpStatus.OK).json(summaries);
    }

    // ===== Entry Handlers =====

    // Each of these returns the whole journal, so the client gets the new entry list in one answer
    public void addEntry(Context ctx) {
        Integer userId = getUserIdOrThrow(ctx);
        Journal journal = journalService.addEntry(parseId(ctx), parseEntryBody(ctx), userId);
        ctx.status(HttpStatus.CREATED).json(mapToResponse(journal));
    }

    public void updateEntry(Context ctx) {
        Integer userId = getUserIdOrThrow(ctx);
        Journal journal = journalService.updateEntry(parseId(ctx), parseEntryId(ctx), parseEntryBody(ctx), userId);
        ctx.status(HttpStatus.OK).json(mapToResponse(journal));
    }

    public void removeEntry(Context ctx) {
        Integer userId = getUserIdOrThrow(ctx);
        Journal journal = journalService.removeEntry(parseId(ctx), parseEntryId(ctx), userId);
        ctx.status(HttpStatus.OK).json(mapToResponse(journal));
    }

    // ===== Endpoints =====

    @Override
    public void addEndpoints() {
        post("journals", this::create);
        get("journals/random", this::randomByUserId);
        get("journals/{id}", this::getById);
        get("journals", this::getAllById);
        put("journals/{id}", this::updateById);
        delete("journals/{id}", this::deleteById);

        post("journals/{id}/entries", this::addEntry);
        put("journals/{id}/entries/{entryId}", this::updateEntry);
        delete("journals/{id}/entries/{entryId}", this::removeEntry);
    }
}
