export const metadata = {
  title: "Samsung Bridge",
  description: "Bridge controller",
};

export default function RootLayout({ children }) {
  return (
    <html lang="ar">
      <body>{children}</body>
    </html>
  );
}
