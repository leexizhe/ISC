package sg.isc.registration.participant;

import static sg.isc.registration.common.ApiPaths.API_V1;

import jakarta.validation.Valid;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import sg.isc.registration.common.PageQuery;
import sg.isc.registration.common.PageResponse;
import sg.isc.registration.core.PassportPhoto;

@RestController
@RequestMapping(API_V1 + "/participants")
@RequiredArgsConstructor
public class ParticipantController {

    // Photo URLs carry a version (?v=), so each version can be cached by the browser for good.
    private static final CacheControl PHOTO_CACHE =
            CacheControl.maxAge(Duration.ofDays(365)).cachePrivate();

    private final ParticipantService participantService;
    private final ParticipantPhotoService participantPhotoService;

    @GetMapping
    public PageResponse<ParticipantResponse> search(
            @RequestParam(required = false) String q, @Valid @ModelAttribute PageQuery pageQuery) {
        return participantService.search(q, pageQuery);
    }

    @GetMapping("/lookup")
    public ParticipantResponse lookup(@RequestParam String idNumber) {
        return participantService.lookup(idNumber);
    }

    @GetMapping("/{participantId}")
    public ParticipantDetailResponse detail(@PathVariable Long participantId) {
        return participantService.detail(participantId);
    }

    @PostMapping(path = "/{participantId}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ParticipantResponse savePhoto(@PathVariable Long participantId, @RequestParam MultipartFile file) {
        return participantPhotoService.save(participantId, file);
    }

    @GetMapping("/{participantId}/photo")
    public ResponseEntity<byte[]> photo(@PathVariable Long participantId) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(PassportPhoto.CONTENT_TYPE))
                .cacheControl(PHOTO_CACHE)
                .body(participantPhotoService.photo(participantId));
    }

    @DeleteMapping("/{participantId}/photo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePhoto(@PathVariable Long participantId) {
        participantPhotoService.delete(participantId);
    }
}
