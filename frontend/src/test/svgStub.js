// Stub SVG cho Jest: transform mặc định của react-scripts 5 không tương thích React 19.
import { forwardRef } from "react";

export const ReactComponent = forwardRef(function SvgStub(props, ref) {
  return <svg ref={ref} {...props} />;
});
const src = "icon.svg";
export default src;
