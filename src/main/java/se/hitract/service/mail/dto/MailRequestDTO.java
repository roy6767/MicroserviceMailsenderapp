package se.hitract.service.mail.dto;

import lombok.*;
import se.hitract.model.*;
import se.hitract.model.domains.MAIL_TYPE;
import se.hitract.service.MailAttachment;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MailRequestDTO {

    private OrderDtoMS order;
    private String hitMemberIdHash;
    private Long paymentOptionId;
    private String feedbackReason;
    private String cancelledReason;
    private String activationCode;
    private String membershipOfferName;
    private String hitClubLogo;
    private String hitMemberStatus;
    private boolean orderIncludesNonTickets;
    private String personal;
    private String replyTo;
    List<String> cc = new ArrayList<>();
    private MAIL_TYPE mailType;
    List<String> emails = new ArrayList<>();
    private Map<String, Object> propertiesData;
    private String entityType;
    private Long entityId;
    private Long studentId;
    private String fromMail;
    private String subject;
    private String content;
    private String firstName;
    private String merchantCode;
    private Long userProductId;
    private String token;
    private Date fromDate;
    private Date toDate;
    private Double totalTransfer;
    private Double totalTransferFee;
    private Double totalPayout;
    private String language;
    private boolean newSite;
    private String message;
    private String hitEventName;
    private ImageDTO headerLogo;
    private ImageDTO logo;
    private ImageDTO image;
    private HitMemberDTO hitMemberDTO;
    private HitMemberMailDTO hitMemberMailDTO;
    private List<MailAttachment> mailAttachments;
    private Long transactionId;
    private ContactInfoMailDTO contactInfoMailDTO;
    private String hitClubName;
    private String traceId;

}