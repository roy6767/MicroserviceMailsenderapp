package se.hitract.service;

import java.util.List;
import java.util.function.Supplier;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import se.hitract.model.*;
import se.hitract.model.domains.MAIL_TYPE;
import se.hitract.model.enums.EntityType;
import se.hitract.repository.SentMailRepository;
import se.hitract.service.mail.dto.ContactInfoMailDTO;
import se.hitract.service.mail.dto.MailRequestDTO;

@Slf4j
@Service
public class MailSenderService {

    @Autowired
    private MailgunHttpService mailgunHttpService;
    @Autowired
    private MailContentBuilderService mailContentBuilderService;
    @Autowired
    private PropertiesService propertiesService;
    @Autowired
    private SentMailRepository sentMailRepository;

    public void sendM1(MailRequestDTO request) {

        String content = mailContentBuilderService.sendM1();
        request.setContent(content);
        request.setPersonal("");
        request.setFromMail("noreply@hitract.se");
        request.setSubject("Uppdatering av våra Användarvillkor och Integritetspolicy");
        mailgunHttpService.send2(request);
    }

    public void sendSpecialMail(MailRequestDTO request) {

        String content = mailContentBuilderService.sendSpecialMail(request.getFirstName());
        request.setContent(content);
        request.setFromMail("noreply@hitract.se");
        request.setSubject("Mailutskick");
        request.setPersonal("Hitract");
        mailgunHttpService.send2(request);
    }

    public void sendPaymentReport(MailRequestDTO request) {

        request.setContent(mailContentBuilderService.paymentReport(request.getFromDate(), request.getToDate()));
        request.setFromMail("noreply@hitract.se");
        request.setSubject("Rapport hitract - ny rapport skapad");
        request.setPersonal("");
        mailgunHttpService.send2(request);
    }

    public void sendPaymentReportNoData(MailRequestDTO request) {

        request.setContent(mailContentBuilderService.paymentReportNoData(request.getFromDate(), request.getToDate()));
        request.setFromMail("noreply@hitract.se");
        request.setSubject("Rapport hitract - ingen data för perioden");
        request.setPersonal("");
        mailgunHttpService.send2(request);
    }

    public void sendHitClubInviteMail(MailRequestDTO request) {

        HitMemberDTO hitMember = request.getHitMemberDTO();
        HitClubSmallPushDTO hitClub = hitMember.getHitClub();

        request.setContent(mailContentBuilderService.hitClubInviteMail(hitMember));
        String hitClubName = hitClub.getHitClubName();
        request.setPersonal(hitClubName);
        request.setFromMail((hitClub.getHitClubMailName() != null ? hitClub.getHitClubMailName() : "noreply") + "@hitract.se");
        request.setSubject(hitClubName + " || " + "Din aktiveringskod " + hitMember.getActivationCode());
        mailgunHttpService.send2(request);
    }

    public void sendStudentSigInInMail(MailRequestDTO request) {

        request.setFromMail("login@hitract.se");
        request.setSubject(request.getLanguage().equals("sv") ? "Logga in på hitract" : "Login to hitract");
        String content = buildContent(() -> mailContentBuilderService.studentSignInContent(request), request.getEmails());
        request.setContent(content);
        mailgunHttpService.send(request);
    }

    public void sendStudentSignUpMail(MailRequestDTO request) {

        request.setFromMail("login@hitract.se");
        request.setSubject(request.getLanguage().equals("sv") ? "Nytt konto på hitract" : "New account on hitract");
        String content = buildContent(() -> mailContentBuilderService.studentSignUpContent(request), request.getEmails());
        request.setContent(content);
        mailgunHttpService.send(request);
    }

    public void sendHitClubSignupInMail(MailRequestDTO request) {

        request.setFromMail("login@hitract.se");
        request.setSubject(request.getLanguage().equals("sv") ? "Logga in på hitract" : "Login to hitract");
        String content = buildContent(() -> mailContentBuilderService.hitClubSignInContent(request), request.getEmails());
        request.setContent(content);
        mailgunHttpService.send2(request);
    }

    public void sendCompanySignInMail(MailRequestDTO request) {

        request.setFromMail("login@hitract.se");
        request.setSubject(request.getLanguage().equals("sv") ? "Logga in på hitract" : "Login to hitract");
        String content = buildContent(() -> mailContentBuilderService.companySignInContent(request), request.getEmails());
        request.setContent(content);
        mailgunHttpService.send(request);
    }

    public void sendCompanySignupUpMail(MailRequestDTO request) {

        request.setFromMail("login@hitract.se");
        request.setSubject(request.getLanguage().equals("sv") ? "Nytt konto på hitract" : "New account on hitract");
        String content = buildContent(() -> mailContentBuilderService.companySignUpContent(request), request.getEmails());
        request.setContent(content);
        mailgunHttpService.send(request);
    }

    private String buildContent(Supplier<String> contentSupplier, List<String> emails) {
        if (emails == null || emails.isEmpty()) {
            log.error("Attempted to build mail content but no recipients were provided.");
            throw new IllegalArgumentException("Email list cannot be empty");
        }
        String content;
        content = contentSupplier.get();
        return content;
    }

    public void confirmEmail(MailRequestDTO request) {
        request.setFromMail("noreply@hitract.se");
        request.setSubject("Bekräfta din mail");
        String content = buildContent(() -> mailContentBuilderService.confirmEmail(request), request.getEmails());
        request.setContent(content);
        mailgunHttpService.send2(request);
    }

    public void sendReceipt(MailRequestDTO request) {
        if (sentMailRepository.existsByMailTypeAndEntityTypeAndEntityId(
                MAIL_TYPE.RECEIPT, EntityType.TRANSACTION, request.getEntityId())) {
            log.debug("Receipt already sent for transactionId={}, skipping.", request.getEntityId());
            return;
        }
        boolean isSv = !"en".equals(request.getLanguage());
        request.setFromMail("noreply@hitract.se");
        request.setSubject(isSv ? "Kvitto" : "Receipt");
        String content = buildContent(() -> mailContentBuilderService.sendReceipt(request), request.getEmails());
        request.setContent(content);
        mailgunHttpService.send(request);
    }

    public void sendNewContactInfoMail(MailRequestDTO request) {
        ContactInfoMailDTO dto = request.getContactInfoMailDTO();
        String subject = (propertiesService.isProd() ? "" : "*** TEST environment *** ")
                + (dto.getSubject() != null ? dto.getSubject() : "No subject")
                + " [#" + dto.getContactInfoId() + "]";
        request.setFromMail("info@hitract.se");
        request.setSubject(subject);
        String content = buildContent(() -> mailContentBuilderService.sendContactInfo(request), request.getEmails());
        request.setContent(content);
        mailgunHttpService.send2(request);
    }

    public void sendErrorMail(MailRequestDTO request) {

        String content = mailContentBuilderService.sendError(request.getMessage());
        request.setContent(content);
        request.setFromMail("noreply@hitract.se");
        request.setSubject("hitract error");
        mailgunHttpService.send2(request);
    }

    public void sendWebMemberStatusChanged(MailRequestDTO request) {

        String subject;

        if (request.getHitMemberMailDTO().getPaymentOptionId() == null) {
            subject = "hitract - din medlemsansökan [" + request.getHitMemberMailDTO().getHitClubName() + "]";
        } else {
            if (request.getHitMemberMailDTO().getHitMemberStatus().equals("MEMBER")) {
                subject = "hitract - du är medlem [" + request.getHitMemberMailDTO().getHitClubName() + "]";
            } else if (request.getHitMemberMailDTO().getHitMemberStatus().equals("PENDING_PAYMENT")) {
                subject = "hitract - betala medlemsavgift [" + request.getHitMemberMailDTO().getHitClubName() + "]";
            } else {
                throw new RuntimeException("Subject Couldnt resolve for WebMemberStatusChanged");
            }
        }

        String content = mailContentBuilderService.sendWebMemberStatusChanged(request);
        request.setContent(content);
        request.setFromMail("noreply@hitract.se");
        request.setSubject(subject);
        mailgunHttpService.send2(request);
    }

    public void sendWebOrderPayed(MailRequestDTO request) {
        if (sentMailRepository.existsByMailTypeAndEntityTypeAndEntityId(
                MAIL_TYPE.WEB_ORDER_PAYED, EntityType.ORDER, request.getEntityId())) {
            log.debug("WebOrderPayed already sent for orderId={}, skipping.", request.getEntityId());
            return;
        }
        request.setFromMail("noreply@hitract.se");
        request.setPersonal("");
        request.setEntityType("ORDER");
        request.setContent(mailContentBuilderService.sendWebOrderPayed(request.getHitEventName(),
                request.getEntityId(), request.isOrderIncludesNonTickets(), request.getHitClubName()));
        mailgunHttpService.send2(request);
    }
    //@Async spawns a separate thread, so if sending fails the exception never reaches Rqueue's retry mechanism — it silently disappears.
    public void sendUserProductUsed(MailRequestDTO request) {
        if (sentMailRepository.existsByMailTypeAndEntityTypeAndEntityId(
                MAIL_TYPE.USER_PRODUCT_USED, EntityType.USER_PRODUCT, request.getEntityId())) {
            log.debug("UserProductUsed already sent for userProductId={}, skipping.", request.getEntityId());
            return;
        }
        request.setFromMail("noreply@hitract.se");
        request.setPersonal("");
        request.setContent(mailContentBuilderService.sendUserProductUsed(request.getUserProductId()));
        request.setSubject("hitract - din biljett har checkats in");
        request.setEntityType("USER_PRODUCT");
        mailgunHttpService.send2(request);
    }

    public void sendHitClubMemberPayMail(MailRequestDTO request) {

        String content = mailContentBuilderService.sendHitClubMemberPayMail(request);
        request.setContent(content);
        request.setPersonal("");
        request.setEntityType("USER_PRODUCT");

        mailgunHttpService.send2(request);
    }

    @Async
    public void sendUserProductUnUsed(MailRequestDTO request) {

        request.setFromMail("noreply@hitract.se");
        String content = mailContentBuilderService.sendUserProductUnUsed(request.getUserProductId());
        request.setContent(content);
        request.setSubject("hitract - din biljett har checkats ut");

        mailgunHttpService.send2(request);
    }

    @Async
    public void sendOrderPayed(MailRequestDTO request) {

        request.setFromMail("noreply@hitract.se");
        request.setEntityType("ORDER");
        request.setContent(mailContentBuilderService.sendOrderPayed(request.getOrder()));
        request.setPersonal("");

        mailgunHttpService.send2(request);
    }

    public void sendPayoutReportNotMatch(MailRequestDTO request) {

        request.setFromMail("noreply@hitract.se");
        request.setContent(mailContentBuilderService.sendPayoutReportNotMatch(request));
        request.setSubject("");
        request.setPersonal("");

        mailgunHttpService.send2(request);
    }

    public void sendChatGroupNotReadMail(MailRequestDTO request) {

        request.setFromMail("noreply@hitract.se");
        request.setContent(mailContentBuilderService.chatGroupNotSeenContent(request));

        mailgunHttpService.send2(request);
    }
}
