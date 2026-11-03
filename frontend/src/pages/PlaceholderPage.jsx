/** Chỗ giữ route cho màn chưa làm; `screen` là mã màn trong Figma (vd. BLD-01). */
export default function PlaceholderPage({ title, screen }) {
  return (
    <section style={{ padding: 'var(--spacing-xl) 0', display: 'grid', gap: 'var(--spacing-xs)' }}>
      <h1 className="text-h1">{title}</h1>
      <p className="text-secondary">{screen ? `Màn ${screen} đang được xây dựng.` : 'Trang đang được xây dựng.'}</p>
    </section>
  );
}
