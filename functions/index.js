const functions = require("firebase-functions");
const admin     = require("firebase-admin");
const sgMail    = require("@sendgrid/mail");
const { marked } = require("marked");

admin.initializeApp();
sgMail.setApiKey(functions.config().sendgrid.key);

const FROM_EMAIL = functions.config().maintrak?.from_email || "maintrak@facility.com";

exports.dispatchNotification = functions.firestore
  .document("notifications/{notificationId}")
  .onWrite(async (change, context) => {
    const data = change.after.data();
    if (!data) return null;
    if (data.status !== "PENDING") return null;

    // Gate: COMPLETION_RELEASE emails only dispatch after Chief approval
    if (data.type === "COMPLETION_RELEASE" && !data.chiefApprovedByUid) {
      functions.logger.info(`[${context.params.notificationId}] Waiting for chief approval`);
      return null;
    }

    const recipients = data.recipients || [];
    if (recipients.length === 0) {
      await change.after.ref.update({ status: "FAILED", error: "No recipients" });
      return null;
    }

    const htmlBody = marked.parse(data.bodyMarkdown || "");
    const msg = {
      to:      recipients,
      from:    FROM_EMAIL,
      subject: data.subject,
      html:    wrapInTemplate(data.subject, htmlBody),
      text:    data.bodyMarkdown,
    };

    try {
      await sgMail.sendMultiple(msg);
      await change.after.ref.update({
        status: "SENT",
        sentAt: admin.firestore.FieldValue.serverTimestamp()
      });
      functions.logger.info(`Dispatched: ${data.subject}`);
    } catch (err) {
      functions.logger.error("SendGrid error:", err);
      await change.after.ref.update({ status: "FAILED", error: err.message });
    }
    return null;
  });

// Called when Chief approves — updates notification to trigger email dispatch
exports.onChiefApproval = functions.firestore
  .document("notifications/{notificationId}")
  .onUpdate(async (change, context) => {
    const before = change.before.data();
    const after  = change.after.data();
    if (!before || !after) return null;

    // Trigger dispatch if chiefApprovedByUid was just set
    if (!before.chiefApprovedByUid && after.chiefApprovedByUid &&
        after.type === "COMPLETION_RELEASE" && after.status === "PENDING") {
      await change.after.ref.update({ status: "PENDING" }); // re-trigger onWrite
    }
    return null;
  });

function wrapInTemplate(title, body) {
  return `
<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8">
  <style>
    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
           background: #f5f5f5; margin: 0; padding: 20px; }
    .container { max-width: 600px; margin: 0 auto; background: white;
                 border-radius: 8px; overflow: hidden; box-shadow: 0 2px 8px rgba(0,0,0,0.1); }
    .header { background: #1A6DFF; color: white; padding: 20px 24px; }
    .header h1 { margin: 0; font-size: 18px; letter-spacing: 0.5px; }
    .header p { margin: 4px 0 0; font-size: 12px; opacity: 0.8; }
    .body { padding: 24px; color: #333; line-height: 1.6; }
    .footer { background: #f9f9f9; border-top: 1px solid #eee;
              padding: 12px 24px; font-size: 12px; color: #999; }
  </style>
</head>
<body>
  <div class="container">
    <div class="header">
      <h1>MAINTRAK</h1>
      <p>Maintenance Tracking System</p>
    </div>
    <div class="body">${body}</div>
    <div class="footer">
      This is an automated notification from MAINTRAK. Do not reply to this email.
    </div>
  </div>
</body>
</html>`;
}
