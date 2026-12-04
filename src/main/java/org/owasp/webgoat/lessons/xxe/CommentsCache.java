/*
 * SPDX-FileCopyrightText: Copyright © 2017 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.xxe;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import java.io.StringReader;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import javax.xml.XMLConstants;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

@Component
@Scope("singleton")
public class CommentsCache {

  static class Comments extends ArrayList<Comment> {
    void sort() {
      sort(Comparator.comparing(Comment::getDateTime).reversed());
    }
  }

  private static final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd, HH:mm:ss");

  /** The comments every user sees from the start. */
  private static final Comments defaultComments = new Comments();

  /** Comments that users posted for all users to see. */
  private static final Comments comments = new Comments();

  private static final Map<WebGoatUser, Comments> userComments = new HashMap<>();

  public CommentsCache() {
    synchronized (CommentsCache.class) {
      if (defaultComments.isEmpty()) {
        var now = LocalDateTime.now().format(fmt);
        defaultComments.add(new Comment("webgoat", now, "Silly cat...."));
        defaultComments.add(
            new Comment("guest", now, "I think I will use this picture in one of my projects."));
        defaultComments.add(new Comment("guest", now, "Lol!! :-)."));
      }
    }
  }

  protected Comments getComments(WebGoatUser user) {
    synchronized (CommentsCache.class) {
      Comments allComments = new Comments();
      Comments commentsByUser = userComments.get(user);
      if (commentsByUser != null) {
        allComments.addAll(commentsByUser);
      }
      allComments.addAll(comments);
      allComments.addAll(defaultComments);
      allComments.sort();
      return allComments;
    }
  }

  /**
   * Notice this parse method is not a "trick" to get the XXE working, we need to catch some of the
   * exception which might happen during when users post message (we want to give feedback track
   * progress etc). In real life the XmlMapper bean defined above will be used automatically and the
   * Comment class can be directly used in the controller method (instead of a String)
   */
  protected Comment parseXml(String xml, boolean securityEnabled)
      throws XMLStreamException, JAXBException {
    var jc = JAXBContext.newInstance(Comment.class);
    var xif = XMLInputFactory.newInstance();

    // TODO fix me disabled for now.
    if (securityEnabled) {
      xif.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, ""); // Compliant
      xif.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, ""); // compliant
    }

    var xsr = xif.createXMLStreamReader(new StringReader(xml));

    var unmarshaller = jc.createUnmarshaller();
    return (Comment) unmarshaller.unmarshal(xsr);
  }

  public void addComment(Comment comment, WebGoatUser user, boolean visibleForAllUsers) {
    comment.setDateTime(LocalDateTime.now().format(fmt));
    comment.setUser(user.getUsername());
    synchronized (CommentsCache.class) {
      if (visibleForAllUsers) {
        comments.add(comment);
      } else {
        userComments.computeIfAbsent(user, u -> new Comments()).add(comment);
      }
    }
  }

  /**
   * Removes the comments of one user, also the ones other users see. A reset of any lesson calls
   * this, so it must not remove the comments of other users.
   */
  public void reset(WebGoatUser user) {
    synchronized (CommentsCache.class) {
      comments.removeIf(comment -> user.getUsername().equals(comment.getUser()));
      userComments.remove(user);
    }
  }
}
