package se.hitract.service.mail.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class ContactInfoMailDTO {

    private Long contactInfoId;
    private String name;
    private String email;
    private String phone;
    private String subject;
    private String content;
    private String contactInfoType;
    private String contactInfoSubType;
    private boolean fromApp;
    private List<AttachmentInfo> attachments;
    private List<String> imageUrls;

    @Getter
    @Builder
    public static class AttachmentInfo {
        private String filename;
        private String url;
    }
}
