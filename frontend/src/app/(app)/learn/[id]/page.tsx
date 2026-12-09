"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { completeLesson, listCompletedLessons, listLessons, type Lesson } from "@/lib/api";

export default function LessonPage() {
  const { id: raw } = useParams<{ id: string }>();
  const id = Number(raw);
  const [lessons, setLessons] = useState<Lesson[] | null>(null);
  const [done, setDone] = useState<number[]>([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let live = true;
    Promise.allSettled([listLessons(), listCompletedLessons()]).then(([l, d]) => {
      if (!live) return;
      setLessons(l.status === "fulfilled" ? l.value : []);
      setDone(d.status === "fulfilled" ? d.value : []);
    });
    return () => {
      live = false;
    };
  }, []);

  if (lessons === null) return <div className="k-dash" aria-busy="true" />;

  const index = lessons.findIndex((l) => l.id === id);
  const lesson = lessons[index];
  if (!lesson) {
    return (
      <div className="k-dash">
        <section className="k-card k-empty">
          <h2>We could not find that guide</h2>
          <p>It may have been unpublished, or the server isn&apos;t answering.</p>
          <Link href="/learn" className="k-btn dark small">
            Back to Learn
          </Link>
        </section>
      </div>
    );
  }

  const isDone = done.includes(lesson.id);
  const following = lessons.slice(index + 1).find((l) => !done.includes(l.id)) ?? lessons.find((l) => l.id !== lesson.id && !done.includes(l.id));

  async function finish() {
    setBusy(true);
    setError(null);
    try {
      setDone(await completeLesson(lesson.id));
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not save your progress. Try again.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="k-dash k-reader">
      <article className="k-card">
        <div className="k-row left">
          <span className="k-chip quiet">{lesson.category}</span>
          <span className="k-label">{lesson.minutes} min read</span>
          {isDone && <span className="k-chip gain">Done</span>}
        </div>
        <h2 className="k-upnext-title">{lesson.title}</h2>
        <p className="k-sub body">{lesson.summary}</p>
        <div className="k-prose">
          {lesson.content.split(/\n\s*\n/).map((p, i) => (
            <p key={i}>{p}</p>
          ))}
        </div>

        {error && (
          <p role="alert" className="k-error banner">
            {error}
          </p>
        )}

        <div className="k-row left k-reader-actions">
          {isDone ? (
            <span role="status" className="k-success">
              Marked as done.
            </span>
          ) : (
            <button type="button" className="k-btn dark" disabled={busy} onClick={finish}>
              {busy ? "Saving" : "Mark as done"}
            </button>
          )}
          {following ? (
            <Link href={`/learn/${following.id}`} className="k-btn quiet-fill">
              Next guide: {following.title}
            </Link>
          ) : (
            <Link href="/learn" className="k-btn quiet-fill">
              Back to all guides
            </Link>
          )}
        </div>
      </article>
    </div>
  );
}
