"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { Mascot } from "@/components/app/Mascot";
import { usePageTitle } from "@/components/app/PageTitle";
import { completeLesson, listCompletedLessons, listLessons, type Lesson } from "@/lib/api";

export default function LessonPage() {
  const { id: raw } = useParams<{ id: string }>();
  const id = Number(raw);
  const [lessons, setLessons] = useState<Lesson[] | null>(null);
  const [done, setDone] = useState<number[]>([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const index0 = lessons?.findIndex((l) => l.id === id) ?? -1;
  usePageTitle(lessons && index0 >= 0 ? lessons[index0].title : null);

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

  const percent = lessons.length ? Math.round((done.length / lessons.length) * 100) : 0;

  return (
    <div className="k-dash k-reader">
      <section className="k-card dark k-lessonhero k-phone" aria-hidden="true">
        <div className="k-row">
          <div className="k-herotext">
            <div className="k-row left">
              <span className="k-chip sage">{lesson.category}</span>
              <span className="k-label">{lesson.minutes} min read</span>
              {isDone && <span className="k-chip gain">Done</span>}
            </div>
            <p className="k-herotitle">{lesson.title}</p>
          </div>
          <div className="k-mascot-box">
            <Mascot variant="smile" />
          </div>
        </div>
        <div className="k-meter">
          <div style={{ width: `${percent}%` }} />
        </div>
      </section>

      <article className="k-card" aria-label={lesson.title}>
        <div className="k-row left k-desk">
          <span className="k-chip sage">{lesson.category}</span>
          <span className="k-label">{lesson.minutes} min read</span>
          {isDone && <span className="k-chip gain">Done</span>}
        </div>
        <p className="k-lead">{lesson.summary}</p>
        <div className="k-prose">
          {lesson.content.split(/\n\s*\n/).map((block, i) => {
            const text = block.trim();
            if (text.startsWith("## ")) return <h3 key={i}>{text.slice(3)}</h3>;
            const takeaway = text.match(/^key takeaway:\s*/i);
            if (takeaway)
              return (
                <div key={i} className="k-callout">
                  <strong>Key takeaway</strong>
                  <p>{text.slice(takeaway[0].length)}</p>
                </div>
              );
            return <p key={i}>{text}</p>;
          })}
        </div>
      </article>

      <aside className="k-rail" aria-label="Your progress">
        <section className="k-card dark k-railcard">
          <div className="k-row k-desk">
            <div>
              <span className="k-label">
                Guide {index + 1} of {lessons.length}
              </span>
              <h2>{lesson.category}</h2>
            </div>
            <div className="k-mascot-box">
              <Mascot variant="smile" />
            </div>
          </div>
          <div className="k-desk">
            <div className="k-meter" role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={percent} aria-label="Guides finished">
              <div style={{ width: `${percent}%` }} />
            </div>
            <p className="k-label k-railnote">
              {done.length} of {lessons.length} guides done
            </p>
          </div>
          {error && (
            <p role="alert" className="k-error banner">
              {error}
            </p>
          )}
          {isDone ? (
            <p role="status" className="k-doneline">
              You finished this guide.
            </p>
          ) : (
            <button type="button" className="k-btn sage wide" disabled={busy} onClick={finish}>
              {busy ? "Saving" : "Mark lesson complete"}
            </button>
          )}
        </section>

        <section className="k-card k-railnext">
          {following ? (
            <>
              <span className="k-label k-desk">Up next</span>
              <h3 className="k-title k-desk">{following.title}</h3>
              <p className="k-sub body k-desk">{following.summary}</p>
              <Link href={`/learn/${following.id}`} className="k-btn quiet-fill wide">
                <span className="k-desk">Read next lesson</span>
                <span className="k-pct">Next: {following.title}</span>
              </Link>
            </>
          ) : (
            <>
              <span className="k-label">All caught up</span>
              <p className="k-sub body">You have finished every guide for now.</p>
              <Link href="/learn" className="k-btn quiet-fill wide">
                Back to all guides
              </Link>
            </>
          )}
        </section>
      </aside>
    </div>
  );
}
